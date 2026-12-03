import org.junit.jupiter.api.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.PatternSyntaxException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SVT Test Suite - Member 2 (TC-21 to TC-40)
 * Covers: Customer Management (CustomerForm) and Reservation Management (ReservationForm).
 * Requires JUnit 5 (junit-jupiter-api) on classpath.
 */
@TestMethodOrder(MethodOrderer.MethodName.class)
public class Member2Test {

    private static final String[] DATA_FILES = {"rooms.dat", "cust.dat", "res.dat"};
    private static final Map<String, byte[]> BACKUP_FILES = new HashMap<>();
    private final List<JFrame> openFrames = new ArrayList<>();

    @BeforeAll
    static void backupOriginalDataFiles() throws IOException {
        for (String name : DATA_FILES) {
            Path p = Paths.get(name);
            if (Files.exists(p)) {
                BACKUP_FILES.put(name, Files.readAllBytes(p));
            }
        }
    }

    @AfterAll
    static void restoreOriginalDataFiles() throws IOException {
        for (String name : DATA_FILES) {
            Path p = Paths.get(name);
            if (BACKUP_FILES.containsKey(name)) {
                Files.write(p, BACKUP_FILES.get(name));
            } else {
                Files.deleteIfExists(p);
            }
        }
    }

    @BeforeEach
    void resetDataFiles() throws IOException {
        for (String name : DATA_FILES) {
            Files.deleteIfExists(Paths.get(name));
        }
    }

    @AfterEach
    void disposeOpenedFrames() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (JFrame frame : openFrames) {
                if (frame != null && frame.isDisplayable()) {
                    frame.dispose();
                }
            }
            openFrames.clear();
        });
    }

    // ==================== Helper Methods ====================

    private <T extends JFrame> T trackFrame(T frame) {
        openFrames.add(frame);
        return frame;
    }

    @SuppressWarnings("unchecked")
    private <T> T getPrivateField(Object target, String fieldName) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        return (T) f.get(target);
    }

    private JButton findButtonByText(Container root, String text) {
        for (Component comp : root.getComponents()) {
            if (comp instanceof JButton && text.equals(((JButton) comp).getText())) {
                return (JButton) comp;
            }
            if (comp instanceof Container) {
                JButton found = findButtonByText((Container) comp, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private JOptionPane findOptionPane(Container root) {
        for (Component comp : root.getComponents()) {
            if (comp instanceof JOptionPane) return (JOptionPane) comp;
            if (comp instanceof Container) {
                JOptionPane found = findOptionPane((Container) comp);
                if (found != null) return found;
            }
        }
        return null;
    }

    private String clickAndCaptureDialog(JButton button) throws Exception {
        AtomicReference<String> dialogMessage = new AtomicReference<>();
        javax.swing.Timer timer = new javax.swing.Timer(30, e -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isShowing()) {
                    JDialog dialog = (JDialog) w;
                    if (dialog.isModal()) {
                        JOptionPane pane = findOptionPane(dialog);
                        if (pane != null && pane.getMessage() != null) {
                            dialogMessage.set(pane.getMessage().toString());
                        }
                        dialog.dispose();
                    }
                }
            }
        });
        timer.start();
        try {
            SwingUtilities.invokeAndWait(button::doClick);
        } finally {
            timer.stop();
        }
        return dialogMessage.get();
    }

    private void triggerSearchKeyReleased(JTextField searchField, String query) throws Throwable {
        try {
            SwingUtilities.invokeAndWait(() -> {
                searchField.setText(query);
                KeyEvent event = new KeyEvent(searchField, KeyEvent.KEY_RELEASED,
                        System.currentTimeMillis(), 0, KeyEvent.VK_UNDEFINED,
                        query.isEmpty() ? KeyEvent.CHAR_UNDEFINED : query.charAt(0));
                for (KeyListener kl : searchField.getKeyListeners()) {
                    kl.keyReleased(event);
                }
            });
        } catch (InvocationTargetException ex) {
            throw ex.getCause();
        }
    }

    private void seedRoomAndCustomer() {
        ArrayList<Room> rooms = new ArrayList<>();
        rooms.add(new Room("101", RoomType.SINGLE, BedType.SINGLE, 1500));
        DataManager.save(rooms, "rooms.dat");

        ArrayList<Customer> customers = new ArrayList<>();
        customers.add(new Customer("C01", "Rahim Uddin", "01711000000", "rahim@mail.com"));
        DataManager.save(customers, "cust.dat");
    }

    private Date dateOf(int year, int monthOneBased, int day) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, monthOneBased - 1, day, 12, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    // ==================== TC-21 to TC-29: Customer Management ====================

    @Test
    @DisplayName("TC-21: Register new customer with valid details")
    void tc21_registerCustomerWithValidData() throws Exception {
        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField nameField = getPrivateField(form, "nameField");
        JTextField phoneField = getPrivateField(form, "phoneField");
        JTextField emailField = getPrivateField(form, "emailField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton registerBtn = findButtonByText(form.getContentPane(), "Register Guest");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("C01");
            nameField.setText("Rahim Uddin");
            phoneField.setText("01711000000");
            emailField.setText("rahim@mail.com");
        });
        assertNull(clickAndCaptureDialog(registerBtn));

        assertEquals(1, model.getRowCount());
        assertEquals("C01", model.getValueAt(0, 0));
        assertEquals("Rahim Uddin", model.getValueAt(0, 1));
        assertEquals(1, DataManager.getCust().size());
    }

    @Test
    @DisplayName("TC-22: Register customer with empty fields persists empty record without crash")
    void tc22_registerCustomerEmptyFieldsBehavior() throws Exception {
        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton registerBtn = findButtonByText(form.getContentPane(), "Register Guest");

        assertNull(clickAndCaptureDialog(registerBtn));

        assertEquals(1, model.getRowCount());
        assertEquals("", DataManager.getCust().get(0).getCustomerId());
    }

    @Test
    @DisplayName("TC-23: Register customer with arbitrary email string stores value")
    void tc23_registerCustomerUnvalidatedEmailBehavior() throws Exception {
        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField nameField = getPrivateField(form, "nameField");
        JTextField phoneField = getPrivateField(form, "phoneField");
        JTextField emailField = getPrivateField(form, "emailField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton registerBtn = findButtonByText(form.getContentPane(), "Register Guest");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("C02");
            nameField.setText("Karim");
            phoneField.setText("01811223344");
            emailField.setText("karim-invalid");
        });
        assertNull(clickAndCaptureDialog(registerBtn));

        assertEquals(1, model.getRowCount());
        assertEquals("karim-invalid", DataManager.getCust().get(0).getEmail());
    }

    @Test
    @DisplayName("TC-24: Register customer with non-numeric phone string stores value")
    void tc24_registerCustomerUnvalidatedPhoneBehavior() throws Exception {
        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField nameField = getPrivateField(form, "nameField");
        JTextField phoneField = getPrivateField(form, "phoneField");
        JTextField emailField = getPrivateField(form, "emailField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton registerBtn = findButtonByText(form.getContentPane(), "Register Guest");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("C03");
            nameField.setText("Nadia");
            phoneField.setText("abc12");
            emailField.setText("nadia@mail.com");
        });
        assertNull(clickAndCaptureDialog(registerBtn));

        assertEquals(1, model.getRowCount());
        assertEquals("abc12", DataManager.getCust().get(0).getPhone());
    }

    @Test
    @DisplayName("TC-25: Registering duplicate Customer ID appends second entry in current implementation")
    void tc25_registerDuplicateCustomerIdBehavior() throws Exception {
        ArrayList<Customer> seed = new ArrayList<>();
        seed.add(new Customer("C01", "Rahim Uddin", "01711000000", "rahim@mail.com"));
        DataManager.save(seed, "cust.dat");

        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField nameField = getPrivateField(form, "nameField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton registerBtn = findButtonByText(form.getContentPane(), "Register Guest");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("C01");
            nameField.setText("Duplicate User");
        });
        assertNull(clickAndCaptureDialog(registerBtn));

        assertEquals(2, model.getRowCount());
    }

    @Test
    @DisplayName("TC-26: Search Guest filter matches case-insensitively across table columns")
    void tc26_searchCustomerCaseInsensitiveAndMultiColumnFilter() throws Throwable {
        ArrayList<Customer> seed = new ArrayList<>();
        seed.add(new Customer("C01", "Rahim Uddin", "01711000000", "rahim@mail.com"));
        seed.add(new Customer("C02", "Karim Ali", "01822000000", "karim@mail.com"));
        DataManager.save(seed, "cust.dat");

        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTextField searchField = getPrivateField(form, "searchField");
        JTable table = getPrivateField(form, "customerTable");

        triggerSearchKeyReleased(searchField, "rahim");
        assertEquals(1, table.getRowCount());

        triggerSearchKeyReleased(searchField, "01711");
        assertEquals(1, table.getRowCount());

        triggerSearchKeyReleased(searchField, "");
        assertEquals(2, table.getRowCount());
    }

    @Test
    @DisplayName("TC-27: Search customer with unclosed '[' throws PatternSyntaxException")
    void tc27_searchCustomerRegexSpecialCharThrowsPatternSyntax() throws Exception {
        ArrayList<Customer> seed = new ArrayList<>();
        seed.add(new Customer("C01", "Rahim Uddin", "01711000000", "rahim@mail.com"));
        DataManager.save(seed, "cust.dat");

        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        JTextField searchField = getPrivateField(ref.get(), "searchField");

        assertThrows(PatternSyntaxException.class, () -> triggerSearchKeyReleased(searchField, "["));
    }

    @Test
    @DisplayName("TC-28: Load, Update customer, and verify no-selection prompt messages")
    void tc28_loadAndUpdateCustomerAndNoSelectionPrompts() throws Exception {
        ArrayList<Customer> seed = new ArrayList<>();
        seed.add(new Customer("C01", "Rahim Uddin", "01711000000", "rahim@mail.com"));
        DataManager.save(seed, "cust.dat");

        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTable table = getPrivateField(form, "customerTable");
        JTextField phoneField = getPrivateField(form, "phoneField");
        JButton loadBtn = findButtonByText(form.getContentPane(), "Load Selected");
        JButton updateBtn = findButtonByText(form.getContentPane(), "Update Guest");

        assertEquals("Please select a row to edit.", clickAndCaptureDialog(loadBtn));
        assertEquals("Please select a row to update.", clickAndCaptureDialog(updateBtn));

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        assertNull(clickAndCaptureDialog(loadBtn));
        SwingUtilities.invokeAndWait(() -> phoneField.setText("01799999999"));
        assertNull(clickAndCaptureDialog(updateBtn));

        assertEquals("01799999999", DataManager.getCust().get(0).getPhone());
    }

    @Test
    @DisplayName("TC-29: Delete customer removes from cust.dat without modifying res.dat")
    void tc29_deleteCustomerDoesNotCascadeReservations() throws Exception {
        seedRoomAndCustomer();
        ArrayList<Reservation> resSeed = new ArrayList<>();
        resSeed.add(new Reservation("RES-01", "101", "C01 - Rahim Uddin", new Date(), new Date(), 1500));
        DataManager.save(resSeed, "res.dat");

        AtomicReference<CustomerForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new CustomerForm())));
        CustomerForm form = ref.get();

        JTable table = getPrivateField(form, "customerTable");
        JButton deleteBtn = findButtonByText(form.getContentPane(), "Delete Guest");

        assertEquals("Please select a row to delete.", clickAndCaptureDialog(deleteBtn));

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        assertNull(clickAndCaptureDialog(deleteBtn));

        assertTrue(DataManager.getCust().isEmpty());
        assertEquals(1, DataManager.getRes().size());
    }

    // ==================== TC-30 to TC-40: Reservation Management ====================

    @Test
    @DisplayName("TC-30: Create valid reservation and verify persistence in res.dat")
    void tc30_createValidReservationAndPersist() throws Exception {
        seedRoomAndCustomer();

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        JSpinner checkInSpinner = getPrivateField(form, "checkInSpinner");
        JSpinner checkOutSpinner = getPrivateField(form, "checkOutSpinner");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-01");
            checkInSpinner.setValue(dateOf(2026, 12, 10));
            checkOutSpinner.setValue(dateOf(2026, 12, 12));
            totalField.setText("3000");
        });
        assertNull(clickAndCaptureDialog(confirmBtn));

        assertEquals(1, model.getRowCount());
        assertEquals("RES-01", model.getValueAt(0, 0));
        assertEquals("101", model.getValueAt(0, 1));
        assertEquals("C01 - Rahim Uddin", model.getValueAt(0, 2));
        assertEquals(3000, DataManager.getRes().get(0).getTotal());
    }

    @Test
    @DisplayName("TC-31: Confirm booking with empty rooms/customers catches exception and displays dialog")
    void tc31_confirmBookingWithEmptyComboBoxesShowsDialog() throws Exception {
        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-02");
            totalField.setText("1000");
        });
        String dialog = clickAndCaptureDialog(confirmBtn);

        assertEquals("Please check numeric fields.", dialog);
        assertTrue(DataManager.getRes().isEmpty());
    }

    @Test
    @DisplayName("TC-32: Confirm booking with non-numeric or empty total displays error")
    void tc32_confirmBookingInvalidNumericTotal() throws Exception {
        seedRoomAndCustomer();

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-03");
            totalField.setText("five hundred");
        });
        assertEquals("Please check numeric fields.", clickAndCaptureDialog(confirmBtn));

        SwingUtilities.invokeAndWait(() -> totalField.setText(""));
        assertEquals("Please check numeric fields.", clickAndCaptureDialog(confirmBtn));
        assertEquals(0, model.getRowCount());
    }

    @Test
    @DisplayName("TC-33: Confirm booking with negative integer total parses and saves")
    void tc33_confirmBookingNegativeTotalBehavior() throws Exception {
        seedRoomAndCustomer();

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-04");
            totalField.setText("-1500");
        });
        assertNull(clickAndCaptureDialog(confirmBtn));

        assertEquals(1, model.getRowCount());
        assertEquals(-1500, DataManager.getRes().get(0).getTotal());
    }

    @Test
    @DisplayName("TC-34: Confirm booking with Check-Out earlier than Check-In saves dates as entered")
    void tc34_checkOutBeforeCheckInBehavior() throws Exception {
        seedRoomAndCustomer();

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        JSpinner checkInSpinner = getPrivateField(form, "checkInSpinner");
        JSpinner checkOutSpinner = getPrivateField(form, "checkOutSpinner");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-04B");
            checkInSpinner.setValue(dateOf(2026, 12, 15));
            checkOutSpinner.setValue(dateOf(2026, 12, 10));
            totalField.setText("3000");
        });
        assertNull(clickAndCaptureDialog(confirmBtn));

        assertEquals(1, model.getRowCount());
        Reservation saved = DataManager.getRes().get(0);
        assertTrue(saved.getCheckOut().before(saved.getCheckIn()));
    }

    @Test
    @DisplayName("TC-35: Same-day default Check-In and Check-Out dates booking succeeds")
    void tc35_sameCheckInAndCheckOutDateBoundaryBehavior() throws Exception {
        seedRoomAndCustomer();

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-05");
            totalField.setText("1500");
        });
        assertNull(clickAndCaptureDialog(confirmBtn));

        assertEquals(1, model.getRowCount());
    }

    @Test
    @DisplayName("TC-36: Double-booking same room on overlapping dates appends both reservations")
    void tc36_doubleBookingSameRoomBehavior() throws Exception {
        seedRoomAndCustomer();

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        JSpinner checkInSpinner = getPrivateField(form, "checkInSpinner");
        JSpinner checkOutSpinner = getPrivateField(form, "checkOutSpinner");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton confirmBtn = findButtonByText(form.getContentPane(), "Confirm Booking");

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-01");
            checkInSpinner.setValue(dateOf(2026, 12, 10));
            checkOutSpinner.setValue(dateOf(2026, 12, 12));
            totalField.setText("3000");
        });
        assertNull(clickAndCaptureDialog(confirmBtn));

        SwingUtilities.invokeAndWait(() -> {
            resIdField.setText("RES-06");
            checkInSpinner.setValue(dateOf(2026, 12, 11));
            checkOutSpinner.setValue(dateOf(2026, 12, 13));
            totalField.setText("3000");
        });
        assertNull(clickAndCaptureDialog(confirmBtn));

        assertEquals(2, model.getRowCount());
    }

    @Test
    @DisplayName("TC-37: Load Selected reservation populates fields and leaves combo unchanged on name mismatch")
    void tc37_loadSelectedReservationAfterCustomerRename() throws Exception {
        ArrayList<Room> rooms = new ArrayList<>();
        rooms.add(new Room("101", RoomType.SINGLE, BedType.SINGLE, 1500));
        DataManager.save(rooms, "rooms.dat");

        ArrayList<Customer> customers = new ArrayList<>();
        customers.add(new Customer("C01", "Rahim Uddin", "01711000000", "rahim@mail.com"));
        customers.add(new Customer("C02", "Karim Ali", "01822000000", "karim@mail.com"));
        DataManager.save(customers, "cust.dat");

        ArrayList<Reservation> res = new ArrayList<>();
        res.add(new Reservation("RES-01", "101", "C02 - Karim Ali",
                dateOf(2026, 12, 10), dateOf(2026, 12, 12), 3000));
        DataManager.save(res, "res.dat");

        customers.set(1, new Customer("C02", "Karim Updated", "01822000000", "karim@mail.com"));
        DataManager.save(customers, "cust.dat");

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTable table = getPrivateField(form, "resTable");
        JTextField resIdField = getPrivateField(form, "resIdField");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        JComboBox<Customer> guestCombo = getPrivateField(form, "guestCombo");
        JButton loadBtn = findButtonByText(form.getContentPane(), "Load Selected");

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        assertNull(clickAndCaptureDialog(loadBtn));

        assertEquals("RES-01", resIdField.getText());
        assertEquals("3000", totalField.getText());
        Customer selectedGuest = (Customer) guestCombo.getSelectedItem();
        assertNotNull(selectedGuest);
        assertEquals("C01", selectedGuest.getCustomerId());
    }

    @Test
    @DisplayName("TC-38: Update selected reservation with valid and invalid total")
    void tc38_updateReservationValidAndInvalidTotal() throws Exception {
        seedRoomAndCustomer();
        ArrayList<Reservation> res = new ArrayList<>();
        res.add(new Reservation("RES-01", "101", "C01 - Rahim Uddin",
                dateOf(2026, 12, 10), dateOf(2026, 12, 12), 3000));
        DataManager.save(res, "res.dat");

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTable table = getPrivateField(form, "resTable");
        JTextField totalField = getPrivateField(form, "totalPriceField");
        JButton loadBtn = findButtonByText(form.getContentPane(), "Load Selected");
        JButton updateBtn = findButtonByText(form.getContentPane(), "Update Booking");

        assertEquals("Please select a row to update.", clickAndCaptureDialog(updateBtn));

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        assertNull(clickAndCaptureDialog(loadBtn));

        SwingUtilities.invokeAndWait(() -> totalField.setText("4500"));
        assertNull(clickAndCaptureDialog(updateBtn));
        assertEquals(4500, DataManager.getRes().get(0).getTotal());

        SwingUtilities.invokeAndWait(() -> {
            table.setRowSelectionInterval(0, 0);
            totalField.setText("bad");
        });
        assertEquals("Please check numeric fields.", clickAndCaptureDialog(updateBtn));
        assertEquals(4500, DataManager.getRes().get(0).getTotal());
    }

    @Test
    @DisplayName("TC-39: Delete selected reservation and verify no-selection prompt")
    void tc39_deleteReservationAndNoSelectionPrompt() throws Exception {
        seedRoomAndCustomer();
        ArrayList<Reservation> res = new ArrayList<>();
        res.add(new Reservation("RES-01", "101", "C01 - Rahim Uddin",
                dateOf(2026, 12, 10), dateOf(2026, 12, 12), 3000));
        DataManager.save(res, "res.dat");

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTable table = getPrivateField(form, "resTable");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton deleteBtn = findButtonByText(form.getContentPane(), "Delete Booking");

        assertEquals("Please select a row to delete.", clickAndCaptureDialog(deleteBtn));

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        assertNull(clickAndCaptureDialog(deleteBtn));
        assertEquals(0, model.getRowCount());
        assertTrue(DataManager.getRes().isEmpty());
    }

    @Test
    @DisplayName("TC-40: Search Reservation ID valid match & regex '[' throws PatternSyntaxException")
    void tc40_searchReservationValidAndRegexSpecialChar() throws Throwable {
        seedRoomAndCustomer();
        ArrayList<Reservation> res = new ArrayList<>();
        res.add(new Reservation("RES-01", "101", "C01 - Rahim Uddin",
                dateOf(2026, 12, 10), dateOf(2026, 12, 12), 3000));
        res.add(new Reservation("RES-02", "101", "C01 - Rahim Uddin",
                dateOf(2026, 12, 14), dateOf(2026, 12, 15), 1500));
        DataManager.save(res, "res.dat");

        AtomicReference<ReservationForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new ReservationForm())));
        ReservationForm form = ref.get();

        JTextField searchField = getPrivateField(form, "searchField");
        JTable table = getPrivateField(form, "resTable");

        triggerSearchKeyReleased(searchField, "RES-01");
        assertEquals(1, table.getRowCount());

        assertThrows(PatternSyntaxException.class, () -> triggerSearchKeyReleased(searchField, "["));
    }
}
