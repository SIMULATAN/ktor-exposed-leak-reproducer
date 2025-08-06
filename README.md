# Ktor Exposed Transaction Leak Reproducer
1. Up the `docker-compose.yml` file to start the PostgreSQL database
2. Run the application using `./amper run`
3. Open [http://localhost:8080](http://localhost:8080) in your browser
4. It should print 6 entries. Now, press and hold `Ctrl + R` to simulate concurrent requests until the console prints this error message:
   ```
   org.jetbrains.exposed.exceptions.ExposedSQLException: java.sql.SQLException: Connection is closed
   ```
5. HikariCP periodically reports pool stats in the console. Notice how the number of active connections increases with every erroneous request until it reaches the maximum pool size.


Switching to the commented out version in the `amper.yaml` file will fix the issue, therefore proving the regressing commit.
