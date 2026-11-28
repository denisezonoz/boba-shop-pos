import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.function.LongSupplier;

/** Fetches current restaurant weather from the National Weather Service (SCRUM-188). */
final class WeatherService {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final WeatherCache CACHE = new WeatherCache(System::nanoTime, WeatherService::fetchFromProvider);
    private static final String NWS_API = "https://api.weather.gov";
    private static final long STATION_TTL = Duration.ofDays(1).toNanos();
    // The weather cache serializes provider calls, including station discovery.
    private static StationLookup stationLookup;

    /** Icon identifies the corresponding symbol in the kiosk. */
    record Weather(double temperature, String unit, String condition, int weatherCode, String icon) {
    }

    private record StationLookup(URI point, URI observation, long discoveredAt) {
    }

    private WeatherService() {
    }

    static Weather fetchCurrent() throws IOException, InterruptedException {
        URI endpoint = endpointForLocation(AppConfig.get("WEATHER_LATITUDE"), AppConfig.get("WEATHER_LONGITUDE"));
        return CACHE.get(endpoint);
    }

    @FunctionalInterface
    interface WeatherLoader {
        Weather load(URI endpoint) throws IOException, InterruptedException;
    }

    /** One cache per server process; locking also prevents concurrent refreshes. */
    static final class WeatherCache {
        private static final long TTL = Duration.ofMinutes(10).toNanos();
        private static final long FAILURE_COOLDOWN = Duration.ofSeconds(30).toNanos();
        private final LongSupplier clock;
        private final WeatherLoader loader;
        private URI endpoint;
        private Weather weather;
        private IOException failure;
        private long completedAt;

        WeatherCache(LongSupplier clock, WeatherLoader loader) {
            this.clock = clock;
            this.loader = loader;
        }

        synchronized Weather get(URI requestedEndpoint) throws IOException, InterruptedException {
            if (!requestedEndpoint.equals(endpoint)) {
                endpoint = requestedEndpoint;
                weather = null;
                failure = null;
            }
            long age = clock.getAsLong() - completedAt;
            if (weather != null && age < TTL) return weather;
            if (failure != null && age < FAILURE_COOLDOWN) {
                throw new IOException("Weather provider retry is cooling down", failure);
            }
            // Expired data is not returned as current weather when a refresh fails.
            weather = null;
            failure = null;
            try {
                weather = loader.load(requestedEndpoint);
                completedAt = clock.getAsLong();
                return weather;
            } catch (IOException exception) {
                failure = exception;
                completedAt = clock.getAsLong();
                throw exception;
            }
        }
    }

    private static Weather fetchFromProvider(URI point) throws IOException, InterruptedException {
        if (stationLookup == null || !point.equals(stationLookup.point())
                || System.nanoTime() - stationLookup.discoveredAt() >= STATION_TTL) {
            String stations = fetchJson(point).path("properties").path("observationStations").asText();
            if (!stations.matches("https://api\\.weather\\.gov/gridpoints/[A-Z]{3}/-?\\d+,-?\\d+/stations")) {
                throw new IOException("Weather provider returned an invalid observation station list");
            }
            String station = fetchJson(URI.create(stations)).path("features").path(0)
                    .path("properties").path("stationIdentifier").asText();
            if (!station.matches("[A-Z0-9]+")) {
                throw new IOException("Weather provider returned no observation station");
            }
            URI observation = URI.create(NWS_API + "/stations/" + station + "/observations/latest");
            stationLookup = new StationLookup(point, observation, System.nanoTime());
        }
        return parseCurrent(fetchJson(stationLookup.observation()));
    }

    private static JsonNode fetchJson(URI endpoint) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .header("User-Agent", "project3-team31-weather/1.0")
                .header("Accept", "application/geo+json")
                .timeout(Duration.ofSeconds(4)).GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Weather provider returned HTTP " + response.statusCode());
        }
        JsonNode body = JSON.readTree(response.body());
        if (body == null) {
            throw new IOException("Weather provider returned an empty response");
        }
        return body;
    }

    /** Validate before sending a request; never silently substitute another location. */
    static URI endpointForLocation(String latitude, String longitude) throws IOException {
        double lat = coordinate(latitude, 90, "WEATHER_LATITUDE");
        double lon = coordinate(longitude, 180, "WEATHER_LONGITUDE");
        return URI.create(String.format(Locale.ROOT, "%s/points/%.4f,%.4f", NWS_API, lat, lon));
    }

    private static double coordinate(String value, double limit, String name) throws IOException {
        try {
            double coordinate = Double.parseDouble(value == null ? "" : value.trim());
            if (!Double.isFinite(coordinate) || Math.abs(coordinate) > limit) {
                throw new NumberFormatException();
            }
            return coordinate;
        } catch (NumberFormatException e) {
            throw new IOException(name + " must be a finite number between " + -limit + " and " + limit);
        }
    }

    /** Reject incomplete provider data instead of silently returning zero values. */
    static Weather parseCurrent(JsonNode observation) throws IOException {
        JsonNode properties = observation.path("properties");
        JsonNode temperature = properties.path("temperature");
        JsonNode celsius = temperature.path("value");
        String condition = properties.path("textDescription").asText("").trim();
        if (!celsius.isNumber() || !Double.isFinite(celsius.doubleValue())
                || !"wmoUnit:degC".equals(temperature.path("unitCode").asText())
                || condition.isEmpty()) {
            throw new IOException("Weather provider returned incomplete current conditions");
        }
        int weatherCode = weatherCode(condition.toLowerCase(Locale.ROOT));
        boolean night = properties.path("icon").asText("").contains("/night/");
        String icon = switch (weatherCode) {
            case 0 -> night ? "moon" : "sun";
            case 1, 2 -> night ? "partly-cloudy-night" : "partly-cloudy-day";
            case 3 -> "cloud";
            case 45 -> "fog";
            case 51, 61, 66, 80 -> "rain";
            case 71 -> "snow";
            case 95 -> "thunderstorm";
            default -> "unknown";
        };
        double fahrenheit = Math.round((celsius.doubleValue() * 1.8 + 32) * 10.0) / 10.0;
        return new Weather(fahrenheit, "°F", condition, weatherCode, icon);
    }

    // Preserve the endpoint's WMO-style condition codes for NWS descriptions.
    private static int weatherCode(String description) {
        if (description.contains("thunder")) return 95;
        if (description.contains("snow") || description.contains("sleet")) return 71;
        if (description.contains("freezing rain") || description.contains("freezing drizzle")) return 66;
        if (description.contains("shower")) return 80;
        if (description.contains("rain")) return 61;
        if (description.contains("drizzle")) return 51;
        if (description.contains("fog") || description.contains("mist")) return 45;
        if (description.contains("partly cloudy") || description.contains("partly sunny")) return 2;
        if (description.contains("mostly clear") || description.contains("mostly sunny")) return 1;
        if (description.contains("cloudy") || description.contains("overcast")) return 3;
        if (description.contains("clear") || description.contains("sunny") || description.equals("fair")) return 0;
        return -1;
    }
}
