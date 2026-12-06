import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Statement;

import java.awt.GridLayout;
import java.io.IOException;
import java.awt.BorderLayout;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


// initiate comp for ui
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

// A desktop job tracker that saves applications to a local SQLite database.
public class Main {
    public static void main(String[] args) {
    // Set up the applications table before the window tries to load saved jobs.
        try (Connection db = DriverManager.getConnection("jdbc:sqlite:jobs.db");
             Statement setup = db.createStatement()) {

            String setupSql = Files.readString(Path.of("applications.sql"));
            setup.executeUpdate(setupSql);

        } catch (IOException | SQLException error) {
            JOptionPane.showMessageDialog(null, "Could not set up the database: " + error.getMessage());
            return;
        }


        SwingUtilities.invokeLater(() -> {    // used to initlaise click, typing and other
            JFrame window = new JFrame("Job Tracker");  // new window
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // program exit when you close the window
            window.setSize(600, 400);
            window.setLocationRelativeTo(null);

            JPanel form = new JPanel();
            form.setLayout(new GridLayout(0, 2, 8, 6));
            JTextField companyField = new JTextField(20);
            JTextField jobTitleField = new JTextField(15);
            JButton addButton = new JButton("Add job");

            form.add(new JLabel("Company"));
            form.add(companyField);
            form.add(new JLabel("Job title"));
            form.add(jobTitleField);
            form.add(addButton);

            JTextArea savedJobs = new JTextArea();
            savedJobs.setEditable(false);

            // Register the click handler now. Its code runs each time Add job is clicked.
            addButton.addActionListener(event -> { // Read what the user typed when they clicked the button.
                String company = companyField.getText().trim();
                String jobTitle = jobTitleField.getText().trim();

                // trim() turns an entry containing only spaces into an empty string.
                if (company.isEmpty() || jobTitle.isEmpty()) {
                    JOptionPane.showMessageDialog(window, "Company and job title must be filled.");
                    return;
                }

                // Each question mark is a slot for one value from the form.
                String sql = "INSERT INTO applications (company, job_title) VALUES (?, ?)";

                // Open jobs.db and prepare the SQL command.
                try (Connection db = DriverManager.getConnection("jdbc:sqlite:jobs.db");
                     PreparedStatement insert = db.prepareStatement(sql)) {

                   
                    insert.setString(1, company);
                    insert.setString(2, jobTitle);
                    insert.executeUpdate(); // Save one row in the applications table.
                    savedJobs.append(jobTitle + " at " + company + "\n"); // update after adding

                    JOptionPane.showMessageDialog(window, "Saved: " + jobTitle + " at " + company);
                } catch (SQLException error) {
                    JOptionPane.showMessageDialog(window, "Could not save job: " + error.getMessage());
                }
            });

            window.add(form, BorderLayout.NORTH);
            window.add(new JScrollPane(savedJobs), BorderLayout.CENTER);

            
            String selectSQL = "SELECT company, job_title FROM applications ORDER BY id";

            try (Connection db = DriverManager.getConnection("jdbc:sqlite:jobs.db");
                 PreparedStatement select = db.prepareStatement(selectSQL);
                 ResultSet rows = select.executeQuery()) {

                // next() moves to the next job. It returns false when there are no more rows.
                while (rows.next()) {
                    String company = rows.getString("company");
                    String jobTitle = rows.getString("job_title");
                    savedJobs.append(jobTitle + " at " + company + "\n");
                }
            } catch (SQLException error) {
                JOptionPane.showMessageDialog(window, "Could not load jobs: " + error.getMessage());
            }

            window.setVisible(true);
        });
    }
}