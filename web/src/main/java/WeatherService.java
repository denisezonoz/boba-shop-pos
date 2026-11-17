import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.LongSupplier;

/** Fetches current restaurant weather from Open-Meteo (SCRUM-100). */
final class WeatherService {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final WeatherCache CACHE = new WeatherCache(System::nanoTime, WeatherService::fetchFromProvider);

    /** Icon is a semantic identifier for a future UI, rather than an image URL. */
    record Weather(double temperature, String unit, String condition, int weatherCode, String icon) {
    }

    private WeatherService() {
    }

    // TEMPORARY: hard-coded in place of the live Open-Meteo call (value snapshot from the API). Revert to call the provider.
    static Weather fetchCurrent() throws IOException, InterruptedException {
        return new Weather(60.1, "°F", "Clear", 0, "sun");
    }

    static Weather fetchCurrentFromProvider() throws IOException, InterruptedException {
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

    private static Weather fetchFromProvider(URI endpoint) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Weather provider returned HTTP " + response.statusCode());
        }
        return parseCurrent(response.body());
    }

    /** Validate before sending a request; never silently substitute another location. */
    static URI endpointForLocation(String latitude, String longitude) throws IOException {
        double lat = coordinate(latitude, 90, "WEATHER_LATITUDE");
        double lon = coordinate(longitude, 180, "WEATHER_LONGITUDE");
        return URI.create("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,weather_code,is_day&temperature_unit=fahrenheit");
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
    static Weather parseCurrent(String body) throws IOException {
        JsonNode root = JSON.readTree(body);
        JsonNode current = root == null ? JSON.missingNode() : root.path("current");
        JsonNode temperature = current.path("temperature_2m");
        JsonNode code = current.path("weather_code");
        JsonNode daylight = current.path("is_day");
        if (!temperature.isNumber() || !Double.isFinite(temperature.doubleValue())
                || !code.isIntegralNumber() || !code.canConvertToInt()
                || !daylight.isIntegralNumber() || !daylight.canConvertToInt()
                || (daylight.intValue() != 0 && daylight.intValue() != 1)
                || !"°F".equals(root.path("current_units").path("temperature_2m").asText())) {
            throw new IOException("Weather provider returned incomplete current conditions");
        }
        int weatherCode = code.intValue();
        String condition = switch (weatherCode) {
            case 0 -> "Clear";
            case 1 -> "Mostly clear";
            case 2 -> "Partly cloudy";
            case 3 -> "Cloudy";
            case 45, 48 -> "Foggy";
            case 51, 53, 55 -> "Drizzle";
            case 56, 57 -> "Freezing drizzle";
            case 61, 63, 65 -> "Rain";
            case 66, 67 -> "Freezing rain";
            case 71, 73, 75, 77 -> "Snow";
            case 80, 81, 82 -> "Rain showers";
            case 85, 86 -> "Snow showers";
            case 95, 97 -> "Thunderstorm";
            case 96, 99 -> "Thunderstorm with hail";
            default -> "Unknown";
        };
        String icon = switch (weatherCode) {
            case 0, 1 -> daylight.intValue() == 1 ? "sun" : "moon";
            case 2 -> daylight.intValue() == 1 ? "partly-cloudy-day" : "partly-cloudy-night";
            case 3 -> "cloud";
            case 45, 48 -> "fog";
            case 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "rain";
            case 71, 73, 75, 77, 85, 86 -> "snow";
            case 95, 96, 97, 99 -> "thunderstorm";
            default -> "unknown";
        };
        return new Weather(temperature.doubleValue(), "°F", condition, weatherCode, icon);
    }
}
