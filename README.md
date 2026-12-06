# Job Application Tracker

A Java Swing desktop app for keeping track of job applications. Each application has a company, job title, status and optional application date. Jobs are saved locally in SQLite and loaded the next time the app opens.
![Job tracker showing applications, statuses and application dates](tracker.png)

## Using the tracker

- Enter a company and job title to add a job with the status **Saved**.
- Double-click a company or title, edit it and press **Enter** to save.
- Choose a status directly in the table. Marking a job **Applied** fills in today's date if the date is blank.
- Click a date to pick a day from the calendar. Dates appear as **DD/MM/YYYY**.
- Use **Show jobs** to filter by status. To delete a job, select its row and click **Remove**.

## Run on Windows

The project was made with JDK 25. Open PowerShell in the folder containing `Main.java` and `applications.sql`. Check that `java -version` shows your JDK.

Download the SQLite JDBC driver once:

```powershell
Invoke-WebRequest "https://github.com/xerial/sqlite-jdbc/releases/download/3.54.1.0/sqlite-jdbc-3.54.1.0.jar" -OutFile "sqlite-jdbc.jar"
```

Launch the app from the same folder:

```powershell
java --class-path ".;sqlite-jdbc.jar" Main.java
```

On the first launch, the app reads `applications.sql` to create the table in `jobs.db`.

## How edits are saved

Each application has a unique database ID. Editing or removing a row uses that ID, so two applications can share a company and job title and still be updated independently. The app uses prepared statements to pass values to SQLite. Application dates are stored as `YYYY-MM-DD` and formatted for display in the table.
