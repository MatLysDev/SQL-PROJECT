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

            addButton.addActionListener(event -> { // if button pressed do following
                String company = companyField.getText().trim(); // .trim will remove empty space at end
                String jobTitle = jobTitleField.getText().trim();

                if (company.isEmpty() || jobTitle.isEmpty()) { // handel missing cases 
                    JOptionPane.showMessageDialog(window, "Company and/or Job title missing");
                    return;
                }

                JOptionPane.showMessageDialog(window, jobTitle + " at " + company); //temporary display
            });

            window.add(form);
            window.setVisible(true);
        });
    }
}