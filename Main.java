import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
// initiate comp for ui
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {    // used to initlaise click, typing and other
            JFrame window = new JFrame("Job Tracker");  // new window 
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // program exit when you close the window
            window.setSize(600, 400);
            window.setLocationRelativeTo(null);

            JPanel form = new JPanel();
            JTextField companyField = new JTextField(20);
            JTextField jobTitleField = new JTextField(15);
            JButton addButton = new JButton("Add job");

            form.add(new JLabel("Company"));
            form.add(companyField);
            form.add(new JLabel("Job title"));
            form.add(jobTitleField);
            form.add(addButton);
            
            addButton.addActionListener(event -> { // Read what the user typed when they clicked the button.
                String company = companyField.getText().trim();
                String jobTitle = jobTitleField.getText().trim();

                if (company.isEmpty() || jobTitle.isEmpty()) {
                    JOptionPane.showMessageDialog(window, "Enter a company and a job title.");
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

                    JOptionPane.showMessageDialog(window, "Saved: " + jobTitle + " at " + company);
                } catch (SQLException error) {
                    JOptionPane.showMessageDialog(window, "Could not save job: " + error.getMessage());
                }
            });

            window.add(form);
            window.setVisible(true);
        });
    }
}