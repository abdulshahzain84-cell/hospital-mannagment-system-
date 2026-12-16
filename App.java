import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class App extends JFrame {

    // --- Enums for Priority & Hospital Departments ---
    enum Priority {
        EMERGENCY(1, "Emergency (Immediate)"),
        URGENT(2, "Urgent (High)"),
        NORMAL(3, "Normal (Routine)");

        final int rank;
        final String label;

        Priority(int rank, String label) {
            this.rank = rank;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // --- OOP Patient Model implementing Comparable for PriorityQueue ---
    static class Patient implements Comparable<Patient> {
        final String token;
        final String name;
        final int age;
        final String department;
        final String symptoms;
        final Priority priority;
        final String arrivalTime;
        final int arrivalOrder;

        Patient(String token, String name, int age, String department, String symptoms, Priority priority, int arrivalOrder) {
            this.token = token;
            this.name = name;
            this.age = age;
            this.department = department;
            this.symptoms = symptoms;
            this.priority = priority;
            this.arrivalOrder = arrivalOrder;
            this.arrivalTime = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
        }

        @Override
        public int compareTo(Patient other) {
            // Lower rank number = higher priority (1 = Emergency, 2 = Urgent, 3 = Normal)
            if (this.priority.rank != other.priority.rank) {
                return Integer.compare(this.priority.rank, other.priority.rank);
            }
            // If same priority, earlier arrival goes first (FIFO)
            return Integer.compare(this.arrivalOrder, other.arrivalOrder);
        }
    }

    // --- Data Structures & UI Components ---
    private final PriorityQueue<Patient> waitingQueue = new PriorityQueue<>();
    private int tokenCounter = 101;
    private int treatedCount = 0;

    private final JTextField nameField, ageField, symptomsField;
    private final JComboBox<String> deptBox;
    private final JComboBox<Priority> priorityBox;
    private final DefaultTableModel tableModel;
    private final JTable queueTable;
    private final JLabel currentPatientLabel;
    private final JLabel statsLabel;

    public App() {
        setTitle("Hospital Appointment & Priority Queue Scheduler");
        setSize(900, 560);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // 1. Top Banner: Currently In Consultation
        JPanel bannerPanel = new JPanel(new BorderLayout());
        bannerPanel.setBackground(new Color(230, 242, 255));
        bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(180, 205, 230)),
                BorderFactory.createEmptyBorder(12, 15, 12, 15)
        ));

        currentPatientLabel = new JLabel("Now Serving: [ None - Click 'Call Next Patient' to begin ]");
        currentPatientLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        currentPatientLabel.setForeground(new Color(15, 60, 110));

        JButton callNextButton = new JButton("Call Next Patient  ▶");
        callNextButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        callNextButton.setBackground(new Color(34, 139, 34));
        callNextButton.setForeground(Color.WHITE);
        callNextButton.setFocusPainted(false);

        bannerPanel.add(currentPatientLabel, BorderLayout.CENTER);
        bannerPanel.add(callNextButton, BorderLayout.EAST);

        // 2. Patient Registration Form
        JPanel formPanel = new JPanel(new GridLayout(2, 5, 10, 6));
        formPanel.setBorder(BorderFactory.createTitledBorder("Register New Patient Appointment"));

        nameField = new JTextField();
        ageField = new JTextField();
        deptBox = new JComboBox<>(new String[]{"General Medicine", "Cardiology", "Orthopedics", "Pediatrics", "Emergency / Trauma"});
        symptomsField = new JTextField();
        priorityBox = new JComboBox<>(Priority.values());
        priorityBox.setSelectedItem(Priority.NORMAL);

        formPanel.add(new JLabel("Patient Full Name:"));
        formPanel.add(new JLabel("Age:"));
        formPanel.add(new JLabel("Department:"));
        formPanel.add(new JLabel("Symptoms / Notes:"));
        formPanel.add(new JLabel("Urgency Level:"));

        formPanel.add(nameField);
        formPanel.add(ageField);
        formPanel.add(deptBox);
        formPanel.add(symptomsField);
        formPanel.add(priorityBox);

        // Action Buttons Row
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        JButton bookButton = new JButton("Book Appointment & Add to Queue");
        JButton cancelButton = new JButton("Cancel Selected Appointment");
        JButton clearButton = new JButton("Clear Form");

        actionPanel.add(bookButton);
        actionPanel.add(cancelButton);
        actionPanel.add(clearButton);

        JPanel formWrapper = new JPanel(new BorderLayout());
        formWrapper.add(formPanel, BorderLayout.CENTER);
        formWrapper.add(actionPanel, BorderLayout.SOUTH);

        JPanel topSection = new JPanel(new BorderLayout(0, 8));
        topSection.add(bannerPanel, BorderLayout.NORTH);
        topSection.add(formWrapper, BorderLayout.CENTER);
        add(topSection, BorderLayout.NORTH);

        // 3. Center Live Priority Queue Table
        String[] columns = {"Queue Pos", "Token #", "Patient Name", "Age", "Department", "Priority Level", "Symptoms", "Arrival Time"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        queueTable = new JTable(tableModel);
        queueTable.setRowHeight(25);
        queueTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        queueTable.getColumnModel().getColumn(1).setPreferredWidth(75);
        queueTable.getColumnModel().getColumn(3).setPreferredWidth(45);
        queueTable.getColumnModel().getColumn(5).setPreferredWidth(145);

        JScrollPane scrollPane = new JScrollPane(queueTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Live Patient Waiting Queue (Auto-Sorted by Urgency)"));
        add(scrollPane, BorderLayout.CENTER);

        // 4. Bottom Summary Bar
        statsLabel = new JLabel("Waiting in Queue: 0  |  Emergency Cases: 0  |  Patients Treated Today: 0");
        statsLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statsLabel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));
        add(statsLabel, BorderLayout.SOUTH);

        // --- Event Listeners ---
        bookButton.addActionListener(e -> registerPatient());
        callNextButton.addActionListener(e -> callNextPatient());
        cancelButton.addActionListener(e -> cancelSelectedPatient());
        clearButton.addActionListener(e -> clearForm());

        // Pre-load sample patients so you can immediately see priority sorting in action
        addSampleData();
    }

    private void registerPatient() {
        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        String dept = (String) deptBox.getSelectedItem();
        String symptoms = symptomsField.getText().trim();
        Priority priority = (Priority) priorityBox.getSelectedItem();

        if (name.isEmpty() || ageText.isEmpty() || symptoms.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Patient Name, Age, and Symptoms.", "Missing Details", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int age = Integer.parseInt(ageText);
            if (age <= 0 || age > 120) {
                JOptionPane.showMessageDialog(this, "Please enter a valid age between 1 and 120.", "Invalid Age", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String token = "T-" + tokenCounter++;
            Patient newPatient = new Patient(token, name, age, dept, symptoms, priority, tokenCounter);
            waitingQueue.add(newPatient);

            refreshQueueDisplay();
            clearForm();

            if (priority == Priority.EMERGENCY) {
                JOptionPane.showMessageDialog(this,
                        "EMERGENCY ALERT: " + name + " (" + token + ") has been placed at the front of the queue!",
                        "Priority Triage", JOptionPane.WARNING_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Age must be a valid number.", "Format Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void callNextPatient() {
        if (waitingQueue.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No patients currently waiting in the queue.", "Queue Empty", JOptionPane.INFORMATION_MESSAGE);
            currentPatientLabel.setText("Now Serving: [ None - Waiting Queue Empty ]");
            return;
        }

        // poll() removes and returns the highest-priority patient
        Patient next = waitingQueue.poll();
        treatedCount++;
        currentPatientLabel.setText(String.format(
                "Now Serving: %s  |  %s (Age %d)  —  Dept: %s  [%s]",
                next.token, next.name, next.age, next.department, next.priority.name()
        ));
        refreshQueueDisplay();
    }

    private void cancelSelectedPatient() {
        int selectedRow = queueTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a patient row in the waiting queue to cancel.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String tokenToRemove = tableModel.getValueAt(selectedRow, 1).toString();
        waitingQueue.removeIf(p -> p.token.equals(tokenToRemove));
        refreshQueueDisplay();
    }

    private void refreshQueueDisplay() {
        tableModel.setRowCount(0);

        // Copy PriorityQueue to a sorted List so we display exact service order
        List<Patient> orderedList = new ArrayList<>(waitingQueue);
        Collections.sort(orderedList);

        int emergencyCount = 0;
        int position = 1;

        for (Patient p : orderedList) {
            if (p.priority == Priority.EMERGENCY) {
                emergencyCount++;
            }
            tableModel.addRow(new Object[]{
                    "#" + position++,
                    p.token,
                    p.name,
                    p.age,
                    p.department,
                    p.priority.label,
                    p.symptoms,
                    p.arrivalTime
            });
        }

        statsLabel.setText(String.format(
                "Waiting in Queue: %d  |  Emergency Cases: %d  |  Patients Treated Today: %d",
                orderedList.size(), emergencyCount, treatedCount
        ));
    }

    private void clearForm() {
        nameField.setText("");
        ageField.setText("");
        symptomsField.setText("");
        priorityBox.setSelectedItem(Priority.NORMAL);
    }

    private void addSampleData() {
        waitingQueue.add(new Patient("T-" + tokenCounter++, "Hamza Tariq", 34, "General Medicine", "Mild fever and cough", Priority.NORMAL, tokenCounter));
        waitingQueue.add(new Patient("T-" + tokenCounter++, "Ayesha Siddiqui", 28, "Orthopedics", "Sprained ankle", Priority.URGENT, tokenCounter));
        waitingQueue.add(new Patient("T-" + tokenCounter++, "Zainab Malik", 61, "Cardiology", "Severe chest pain", Priority.EMERGENCY, tokenCounter));
        refreshQueueDisplay();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new App().setVisible(true));
    }
}