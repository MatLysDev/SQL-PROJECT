import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Dialog;
import java.awt.Component;
import java.time.YearMonth;
import java.util.Locale;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

// swing components for the interface
import javax.swing.AbstractCellEditor;
import javax.swing.DefaultCellEditor;
import javax.swing.JDialog;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class Main {

    private static final String DATABASE = "jdbc:sqlite:jobs.db"; // SQLite database address
    private static final String[] STATUSES = {
        "Saved", "Applied", "Interview", "Offer", "Rejected"
    };

    private static final DateTimeFormatter EU_DATE =
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);     // formating rule

    private final JFrame window = new JFrame("Job Tracker");
    private final JTextField companyField = new JTextField();
    private final JTextField jobTitleField = new JTextField();
    private final JComboBox<String> filterBox = new JComboBox<>();

    private final DefaultTableModel model = new DefaultTableModel(
        new String[]{"ID", "Company", "Job title", "Status", "Date applied"}, 0) { //Sets table with these attributes 

        @Override
        public boolean isCellEditable(int row, int column) { // Make sure you cant edit out the id others can be edited 
            return column >= 1 && column <= 4;
        }

        @Override
        public void setValueAt(Object value, int row, int column) { // using objects as we accept different vaule type 

            String text = value.toString().trim(); //get rid of useless space at end if present

            if (column != 4 && text.isEmpty()) {
                JOptionPane.showMessageDialog(window, "Please enter a value."); // we have check for empty
                return;
            }

            // Column 0 holds the database ID for the job being edited
            int id = (int) getValueAt(row, 0);

            String sql;
            //  sets string which is the command based on which collum it is prefroms change to correct value in database 
            if (column == 1) {
                sql = "UPDATE applications SET company = ? WHERE id = ?"; 
            } else if (column == 2) {
                sql = "UPDATE applications SET job_title = ? WHERE id = ?";
            } else if (column == 3) {
                sql = "UPDATE applications SET status = ?, date_applied = CASE "
                    + "WHEN ? = 'Applied' AND date_applied IS NULL THEN date('now', 'localtime') "
                    + "ELSE date_applied END WHERE id = ?";
            } else if (column == 4) {
                sql = "UPDATE applications SET date_applied = ? WHERE id = ?";
            } else {
                return;
            }


            // sql logic 
            try (Connection db = DriverManager.getConnection(DATABASE);
                 PreparedStatement update = db.prepareStatement(sql)) {

                if (column == 4) {
                    update.setString(1, text.isEmpty() ? null : LocalDate.parse(text, EU_DATE).toString()); //data setting if u clear it leave it empty else convert it for SQLite
                } else {
                    update.setString(1, text);  // Company job title and status are already text so nothing needs chaning here
                }
                if (column == 3) {
                    update.setString(2, text);
                    update.setInt(3, id);
                } else {
                    update.setInt(2, id);
                }

                if (update.executeUpdate() == 1) {
                    super.setValueAt(text, row, column);
                    if (column == 3) {
                        // Reload after the editor closes to apply the filter and show any automatic date
                        SwingUtilities.invokeLater(() -> loadJobs());
                    }
                } else {
                    JOptionPane.showMessageDialog(window, "This job could not be found.");
                }
            } catch (SQLException error) {
                JOptionPane.showMessageDialog(window, "Could not save edit: " + error.getMessage());
            }
        }
    };

    private final JTable table = new JTable(model);
    private final JButton removeButton = new JButton("Remove");

    public static void main(String[] args) {
        // Set up the applications table before the window tries to load saved jobs
        try (Connection db = DriverManager.getConnection(DATABASE);
             Statement setup = db.createStatement()) {
            String setupSql = Files.readString(Path.of("applications.sql"));
            setup.executeUpdate(setupSql);
        } catch (IOException | SQLException error) {
            JOptionPane.showMessageDialog(null,
                "Could not set up the database: " + error.getMessage());
            return;
        }

        // Create the window on Swing's event dispatch thread.
        SwingUtilities.invokeLater(() -> {
            new Main().showWindow();
        });
    }

    private void showWindow() {

        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Exit when the window closes.

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("Add a job"));
        JButton addButton = new JButton("Add job");
        form.add(new JLabel("Company"));
        form.add(companyField);
        form.add(new JLabel("Job title"));
        form.add(jobTitleField);
        form.add(addButton);

        filterBox.addItem("All");       // drop down for the search
        for (String status : STATUSES) {
            filterBox.addItem(status);
        }
        JPanel filterPanel = new JPanel();
        filterPanel.add(new JLabel("Show jobs"));
        filterPanel.add(filterBox);
        filterPanel.add(removeButton);
        removeButton.setEnabled(false); // remove button shoduent be on by defult 

        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.NORTH);
        top.add(filterPanel, BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); 
        table.setFillsViewportHeight(true);

        table.setRowHeight(25);
        table.putClientProperty("terminateEditOnFocusLost", true);
        table.getColumnModel().getColumn(3).setCellEditor(
            new DefaultCellEditor(new JComboBox<String>(STATUSES)));
        table.getColumnModel().getColumn(4).setCellEditor(new CalendarEditor());

        // register the click handler Its code runs each time Add job is clicked
        addButton.addActionListener(event -> addJob());
        removeButton.addActionListener(event -> removeJob());
        filterBox.addActionListener(event -> loadJobs());

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                removeButton.setEnabled(table.getSelectedRow() >= 0);
            }
        });

        window.add(top, BorderLayout.NORTH);
        window.add(new JScrollPane(table), BorderLayout.CENTER);
        window.setSize(720, 480);
        window.setLocationRelativeTo(null);

        loadJobs();
        window.setVisible(true);
    }

    private void addJob() {
        // Read what the user typed when they clicked the button
        String company = companyField.getText().trim();
        String jobTitle = jobTitleField.getText().trim();

        // trim() turns an entry containing only spaces into an empty string
        if (company.isEmpty() || jobTitle.isEmpty()) {
            JOptionPane.showMessageDialog(window, "Company and job title must be filled.");
            return;
        }

        // Each question mark is a slot for one value from the form
        String sql = "INSERT INTO applications (company, job_title) VALUES (?, ?)";

        // Open jobs.db and prepare the SQL command
        try (Connection db = DriverManager.getConnection(DATABASE);
             PreparedStatement insert = db.prepareStatement(sql)) {
            insert.setString(1, company);
            insert.setString(2, jobTitle);
            insert.executeUpdate(); // Save one row in the applications table
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(window, "Could not save job: " + error.getMessage());
            return;
        }

        companyField.setText(""); // reset the text field 
        jobTitleField.setText("");
        loadJobs(); // update after adding
        JOptionPane.showMessageDialog(window, "Saved: " + jobTitle + " at " + company);
    }

    private void loadJobs() {

        String filter = (String) filterBox.getSelectedItem();
        String sql = "SELECT id, company, job_title, status, date_applied FROM applications";
        if (!"All".equals(filter)) {
            sql += " WHERE status = ?";
        }
        sql += " ORDER BY id DESC";

        try (Connection db = DriverManager.getConnection(DATABASE);
             PreparedStatement select = db.prepareStatement(sql)) {
            if (!"All".equals(filter)) {
                select.setString(1, filter);
            }

            try (ResultSet rows = select.executeQuery()) {
                model.setRowCount(0);

                // next() moves to the next job it returns false when there are no more rows
                while (rows.next()) {
                    model.addRow(new Object[]{
                        rows.getInt("id"),
                        rows.getString("company"),
                        rows.getString("job_title"),
                        rows.getString("status"),
                        displayDate(rows.getString("date_applied"))
                    });
                }
            }
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(window, "Could not load jobs: " + error.getMessage());
        }
    }

    // SQLite stores ISO dates the table and editor show day/month/year
    private static String displayDate(String storedDate) {
        if (storedDate == null || storedDate.isBlank()) {
            return "";
        }
        try {
            return LocalDate.parse(storedDate).format(EU_DATE);
        } catch (DateTimeParseException error) {
            // Keep older invalid entries visible so the user can correct them
            return storedDate;
        }
    }

    // The date cell opens a small calendar Choosing a day commits the cell edit
    private class CalendarEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton cell = new JButton();
        private String value;
        private YearMonth month;

        @Override
        public Object getCellEditorValue() {
            return value;
        }

        @Override
        public Component getTableCellEditorComponent(JTable owner, Object current,
                boolean selected, int row, int column) {
            value = current == null ? "" : current.toString();
            cell.setText(value);
            month = YearMonth.now();
            try {
                if (!value.isEmpty()) {
                    month = YearMonth.from(LocalDate.parse(value, EU_DATE));
                }
            } catch (DateTimeParseException ignored) {
                // Open on this month if an old date needs correcting.
            }
            SwingUtilities.invokeLater(() -> {
                if (owner.getCellEditor() == this) {
                    openCalendar();
                }
            });
            return cell;
        }

        private void openCalendar() {
            JDialog calendar = new JDialog(window, "Choose date applied",
                Dialog.ModalityType.APPLICATION_MODAL);
            calendar.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

            JPanel header = new JPanel();
            JButton previous = new JButton("<");
            JButton next = new JButton(">");
            JLabel title = new JLabel();
            header.add(previous);
            header.add(title);
            header.add(next);

            JPanel days = new JPanel(new GridLayout(7, 7, 2, 2));
            Runnable drawMonth = () -> {
                title.setText(month.format(DateTimeFormatter.ofPattern("MMMM uuuu", Locale.UK)));
                days.removeAll();
                for (String name : new String[]{"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"}) {
                    days.add(new JLabel(name, SwingConstants.CENTER));
                }
                int offset = month.atDay(1).getDayOfWeek().getValue() - 1;
                for (int slot = 0; slot < 42; slot++) {
                    int day = slot - offset + 1;
                    if (day < 1 || day > month.lengthOfMonth()) {
                        days.add(new JLabel());
                    } else {
                        LocalDate date = month.atDay(day);
                        JButton button = new JButton(String.valueOf(day));
                        button.addActionListener(e -> chooseDate(calendar, date));
                        days.add(button);
                    }
                }
                days.revalidate();
                days.repaint();
            };
            previous.addActionListener(e -> { month = month.minusMonths(1); drawMonth.run(); });
            next.addActionListener(e -> { month = month.plusMonths(1); drawMonth.run(); });
            drawMonth.run();

            JPanel footer = new JPanel();
            JButton today = new JButton("Today");
            JButton clear = new JButton("Clear date");
            today.addActionListener(e -> chooseDate(calendar, LocalDate.now()));
            clear.addActionListener(e -> chooseDate(calendar, null));
            footer.add(today);
            footer.add(clear);

            calendar.add(header, BorderLayout.NORTH);
            calendar.add(days, BorderLayout.CENTER);
            calendar.add(footer, BorderLayout.SOUTH);
            calendar.pack();
            calendar.setLocationRelativeTo(table);
            calendar.setVisible(true);
            if (table.getCellEditor() == this) {
                cancelCellEditing(); // Closing the calendar leaves the old date in place
            }
        }

        private void chooseDate(JDialog calendar, LocalDate date) {
            value = date == null ? "" : date.format(EU_DATE);
            calendar.dispose();
            fireEditingStopped();
        }
    }

    private void removeJob() 
    {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }

        int id = (int) model.getValueAt(row, 0);
        String company = (String) model.getValueAt(row, 1);
        String jobTitle = (String) model.getValueAt(row, 2);
        int choice = JOptionPane.showConfirmDialog(window,
            "Remove " + jobTitle + " at " + company + " (ID " + id + ")?",
            "Remove job", JOptionPane.YES_NO_OPTION);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try (Connection db = DriverManager.getConnection(DATABASE);
             PreparedStatement delete = db.prepareStatement(
                 "DELETE FROM applications WHERE id = ?")) {
            delete.setInt(1, id);
            delete.executeUpdate();
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(window, "Could not remove job: " + error.getMessage());
            return;
        }

        loadJobs();
    }
}
