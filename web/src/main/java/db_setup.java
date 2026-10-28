
/**
 * Stores the username and password used for database setup.
 * 
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public final class db_setup
{
  private final String user;
  private final String pswd;

  /**
   * Creates database setup credentials.
   *
   * @param user_name database username
   * @param password database password
   */
  public db_setup(String user_name, String password)
  {
      this.user = user_name;
      this.pswd = password;
  }

  /**
   * Returns the database username.
   *
   * @return database username
   */
  public String getUser() 
  {
    return user;
  }

  /**
   * Returns the database password.
   *
   * @return database password
   */
  public String getPswd() 
  {
    return pswd;
  }
}