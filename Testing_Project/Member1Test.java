import org.junit.jupiter.api.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SVT Test Suite - Member 1 (TC-01 to TC-20)
 * Covers: Application Launch & Dashboard Navigation, DataManager Serialization, and Room Management (RoomForm).
 * Requires JUnit 5 (junit-jupiter-api) on classpath.
 */
@TestMethodOrder(MethodOrderer.MethodName.class)
public class Member1Test {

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

    private <T extends JFrame> T findVisibleFrameByClass(Class<T> clazz) {
        for (Frame f : Frame.getFrames()) {
            if (clazz.isInstance(f) && f.isDisplayable() && f.isVisible()) {
                return clazz.cast(f);
            }
        }
        return null;
    }

    // ==================== TC-01 to TC-05: Launch & Dashboard ====================

    @Test
    @DisplayName("TC-01: Verify Splash Screen launch transitions to Dashboard")
    void tc01_splashScreenTransitionsToDashboard() throws Exception {
        HotelManagement.main(new String[0]);

        HomeFrame dashboard = null;
        long deadline = System.currentTimeMillis() + 7000;
        while (System.currentTimeMillis() < deadline) {
            dashboard = findVisibleFrameByClass(HomeFrame.class);
            if (dashboard != null) break;
            Thread.sleep(100);
        }

        assertNotNull(dashboard, "HomeFrame dashboard should open after splash completes");
        trackFrame(dashboard);
        assertEquals("Dashboard - Olied's Hotel", dashboard.getTitle());
    }

    @Test
    @DisplayName("TC-02: Navigate from Dashboard to Room Management")
    void tc02_dashboardNavigateToRoomManagement() throws Exception {
        AtomicReference<HomeFrame> homeRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> homeRef.set(trackFrame(new HomeFrame())));
        HomeFrame home = homeRef.get();

        JButton manageRoomsBtn = findButtonByText(home.getContentPane(), "Manage Rooms");
        assertNotNull(manageRoomsBtn);

        SwingUtilities.invokeAndWait(manageRoomsBtn::doClick);
        RoomForm roomForm = findVisibleFrameByClass(RoomForm.class);
        assertNotNull(roomForm, "RoomForm should open when Manage Rooms is clicked");
        trackFrame(roomForm);
        assertFalse(home.isDisplayable(), "HomeFrame should be disposed after navigation");
    }

    @Test
    @DisplayName("TC-03: Navigate from Dashboard to Customer Management")
    void tc03_dashboardNavigateToCustomerManagement() throws Exception {
        AtomicReference<HomeFrame> homeRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> homeRef.set(trackFrame(new HomeFrame())));
        HomeFrame home = homeRef.get();

        JButton customersBtn = findButtonByText(home.getContentPane(), "Customers");
        assertNotNull(customersBtn);

        SwingUtilities.invokeAndWait(customersBtn::doClick);
        CustomerForm customerForm = findVisibleFrameByClass(CustomerForm.class);
        assertNotNull(customerForm, "CustomerForm should open when Customers is clicked");
        trackFrame(customerForm);
        assertFalse(home.isDisplayable(), "HomeFrame should be disposed after navigation");
    }

    @Test
    @DisplayName("TC-04: Navigate from Dashboard to Reservation Management")
    void tc04_dashboardNavigateToReservationManagement() throws Exception {
        AtomicReference<HomeFrame> homeRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> homeRef.set(trackFrame(new HomeFrame())));
        HomeFrame home = homeRef.get();

        JButton resBtn = findButtonByText(home.getContentPane(), "Reservations");
        assertNotNull(resBtn);

        SwingUtilities.invokeAndWait(resBtn::doClick);
        ReservationForm resForm = findVisibleFrameByClass(ReservationForm.class);
        assertNotNull(resForm, "ReservationForm should open when Reservations is clicked");
        trackFrame(resForm);
        assertFalse(home.isDisplayable(), "HomeFrame should be disposed after navigation");
    }

    @Test
    @DisplayName("TC-05: Verify Exit button listener and frame close operations")
    void tc05_exitButtonAndSubFrameCloseOperation() throws Exception {
        AtomicReference<HomeFrame> homeRef = new AtomicReference<>();
        AtomicReference<RoomForm> roomRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            homeRef.set(trackFrame(new HomeFrame()));
            roomRef.set(trackFrame(new RoomForm()));
        });

        JButton exitBtn = findButtonByText(homeRef.get().getContentPane(), "Exit System");
        assertNotNull(exitBtn);
        assertTrue(exitBtn.getActionListeners().length > 0, "Exit System button should have an action listener");
        assertEquals(WindowConstants.EXIT_ON_CLOSE, homeRef.get().getDefaultCloseOperation());
        assertEquals(WindowConstants.HIDE_ON_CLOSE, roomRef.get().getDefaultCloseOperation());
    }

    // ==================== TC-06 to TC-09: DataManager Persistence ====================

    @Test
    @DisplayName("TC-06: Deserialize valid rooms.dat, cust.dat, and res.dat files")
    void tc06_dataManagerDeserializesValidFiles() {
        ArrayList<Room> rooms = new ArrayList<>();
        rooms.add(new Room("R101", RoomType.SINGLE, BedType.SINGLE, 1200));
        ArrayList<Customer> customers = new ArrayList<>();
        customers.add(new Customer("C01", "Alice", "01700000000", "alice@mail.com"));
        ArrayList<Reservation> reservations = new ArrayList<>();
        reservations.add(new Reservation("RES01", "R101", "C01 - Alice", new Date(), new Date(), 1200));

        DataManager.save(rooms, "rooms.dat");
        DataManager.save(customers, "cust.dat");
        DataManager.save(reservations, "res.dat");

        assertEquals(1, DataManager.getRooms().size());
        assertEquals("R101", DataManager.getRooms().get(0).getRoomId());
        assertEquals(1, DataManager.getCust().size());
        assertEquals("Alice", DataManager.getCust().get(0).getName());
        assertEquals(1, DataManager.getRes().size());
        assertEquals("RES01", DataManager.getRes().get(0).getResId());
    }

    @Test
    @DisplayName("TC-07: Graceful startup recovery when .dat files are missing")
    void tc07_dataManagerHandlesMissingFilesGracefully() {
        assertTrue(DataManager.getRooms().isEmpty());
        assertTrue(DataManager.getCust().isEmpty());
        assertTrue(DataManager.getRes().isEmpty());
    }

    @Test
    @DisplayName("TC-08: Corrupted .dat file returns null gracefully without throwing")
    void tc08_dataManagerCorruptedFileReturnsNull() throws IOException {
        File tempCorrupt = File.createTempFile("corrupt_rooms", ".dat");
        tempCorrupt.deleteOnExit();
        Files.write(tempCorrupt.toPath(), "corrupted-non-serialized-bytes".getBytes(StandardCharsets.UTF_8));
        Object loaded = DataManager.load(tempCorrupt.getAbsolutePath());

        assertNull(loaded, "DataManager.load returns null when stream header is corrupted");
    }

    @Test
    @DisplayName("TC-09: Verify Room CRUD data persists across RoomForm reload")
    void tc09_roomDataPersistsAcrossReload() throws Exception {
        AtomicReference<RoomForm> form1Ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> form1Ref.set(trackFrame(new RoomForm())));
        RoomForm form1 = form1Ref.get();

        JTextField idField = getPrivateField(form1, "idField");
        JTextField priceField = getPrivateField(form1, "priceField");
        JComboBox<RoomType> typeCombo = getPrivateField(form1, "typeCombo");
        JComboBox<BedType> bedCombo = getPrivateField(form1, "bedCombo");
        JButton addBtn = findButtonByText(form1.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("R-901");
            typeCombo.setSelectedItem(RoomType.DELUXE);
            bedCombo.setSelectedItem(BedType.KING);
            priceField.setText("5000");
        });
        clickAndCaptureDialog(addBtn);
        SwingUtilities.invokeAndWait(form1::dispose);

        AtomicReference<RoomForm> form2Ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> form2Ref.set(trackFrame(new RoomForm())));
        DefaultTableModel model2 = getPrivateField(form2Ref.get(), "tableModel");

        assertEquals(1, model2.getRowCount());
        assertEquals("R-901", model2.getValueAt(0, 0));
        assertEquals(RoomType.DELUXE, model2.getValueAt(0, 1));
        assertEquals(BedType.KING, model2.getValueAt(0, 2));
        assertEquals(5000, model2.getValueAt(0, 3));
    }

    // ==================== TC-10 to TC-20: Room Management ====================

    @Test
    @DisplayName("TC-10: Add new room with valid inputs")
    void tc10_addRoomWithValidInputs() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        JComboBox<RoomType> typeCombo = getPrivateField(form, "typeCombo");
        JComboBox<BedType> bedCombo = getPrivateField(form, "bedCombo");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("101");
            typeCombo.setSelectedItem(RoomType.SINGLE);
            bedCombo.setSelectedItem(BedType.SINGLE);
            priceField.setText("1500");
        });
        String dialog = clickAndCaptureDialog(addBtn);

        assertNull(dialog);
        assertEquals(1, model.getRowCount());
        assertEquals("101", model.getValueAt(0, 0));
        assertEquals(1500, model.getValueAt(0, 3));
        assertEquals(1, DataManager.getRooms().size());
    }

    @Test
    @DisplayName("TC-11: Verify RoomType & BedType enum options and SUITE/KING creation")
    void tc11_verifyRoomAndBedEnumOptions() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JComboBox<RoomType> typeCombo = getPrivateField(form, "typeCombo");
        JComboBox<BedType> bedCombo = getPrivateField(form, "bedCombo");
        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        assertEquals(4, typeCombo.getItemCount());
        assertEquals(3, bedCombo.getItemCount());

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("501");
            typeCombo.setSelectedItem(RoomType.SUITE);
            bedCombo.setSelectedItem(BedType.KING);
            priceField.setText("8000");
        });
        clickAndCaptureDialog(addBtn);

        Room saved = DataManager.getRooms().get(0);
        assertEquals(RoomType.SUITE, saved.getType());
        assertEquals(BedType.KING, saved.getBed());
    }

    @Test
    @DisplayName("TC-12: Add room with non-numeric price displays error")
    void tc12_addRoomNonNumericPriceShowsError() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("102");
            priceField.setText("abc");
        });
        String dialog = clickAndCaptureDialog(addBtn);

        assertEquals("Invalid Price format", dialog);
        assertEquals(0, model.getRowCount());
    }

    @Test
    @DisplayName("TC-13: Add room with empty price displays error")
    void tc13_addRoomEmptyPriceShowsError() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("103");
            priceField.setText("");
        });
        String dialog = clickAndCaptureDialog(addBtn);

        assertEquals("Invalid Price format", dialog);
        assertEquals(0, model.getRowCount());
    }

    @Test
    @DisplayName("TC-14: Add room with negative integer price parses and saves without crash")
    void tc14_addRoomNegativePriceBehavior() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("104");
            priceField.setText("-500");
        });
        assertNull(clickAndCaptureDialog(addBtn));

        assertEquals(1, model.getRowCount());
        assertEquals(-500, DataManager.getRooms().get(0).getPrice());
    }

    @Test
    @DisplayName("TC-15: Add room with empty Room ID saves empty string ID without crash")
    void tc15_addRoomEmptyIdBehavior() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("");
            priceField.setText("2000");
        });
        assertNull(clickAndCaptureDialog(addBtn));

        assertEquals(1, model.getRowCount());
        assertEquals("", DataManager.getRooms().get(0).getRoomId());
    }

    @Test
    @DisplayName("TC-16: Adding duplicate Room ID appends second entry in current implementation")
    void tc16_addDuplicateRoomIdBehavior() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton addBtn = findButtonByText(form.getContentPane(), "Add Room");

        SwingUtilities.invokeAndWait(() -> {
            idField.setText("101");
            priceField.setText("1500");
        });
        clickAndCaptureDialog(addBtn);

        SwingUtilities.invokeAndWait(() -> priceField.setText("2500"));
        clickAndCaptureDialog(addBtn);

        assertEquals(2, model.getRowCount());
    }

    @Test
    @DisplayName("TC-17: Load Selected populates form fields from selected table row")
    void tc17_loadSelectedRoomPopulatesFields() throws Exception {
        ArrayList<Room> seed = new ArrayList<>();
        seed.add(new Room("201", RoomType.DELUXE, BedType.KING, 4500));
        DataManager.save(seed, "rooms.dat");

        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTable table = getPrivateField(form, "roomTable");
        JTextField idField = getPrivateField(form, "idField");
        JTextField priceField = getPrivateField(form, "priceField");
        JComboBox<RoomType> typeCombo = getPrivateField(form, "typeCombo");
        JComboBox<BedType> bedCombo = getPrivateField(form, "bedCombo");
        JButton loadBtn = findButtonByText(form.getContentPane(), "Load Selected");

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        clickAndCaptureDialog(loadBtn);

        assertEquals("201", idField.getText());
        assertEquals(RoomType.DELUXE, typeCombo.getSelectedItem());
        assertEquals(BedType.KING, bedCombo.getSelectedItem());
        assertEquals("4500", priceField.getText());
    }

    @Test
    @DisplayName("TC-18: Load, Update, and Delete without row selection show prompt messages")
    void tc18_roomActionsWithoutSelectionShowPrompts() throws Exception {
        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JButton loadBtn = findButtonByText(form.getContentPane(), "Load Selected");
        JButton updateBtn = findButtonByText(form.getContentPane(), "Update Room");
        JButton delBtn = findButtonByText(form.getContentPane(), "Delete Selection");

        assertEquals("Please select a row to edit.", clickAndCaptureDialog(loadBtn));
        assertEquals("Please select a row to update.", clickAndCaptureDialog(updateBtn));
        assertEquals("Please select a row to delete.", clickAndCaptureDialog(delBtn));
    }

    @Test
    @DisplayName("TC-19: Update selected room with valid and invalid price")
    void tc19_updateRoomValidAndInvalidPrice() throws Exception {
        ArrayList<Room> seed = new ArrayList<>();
        seed.add(new Room("301", RoomType.SINGLE, BedType.SINGLE, 1500));
        DataManager.save(seed, "rooms.dat");

        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTable table = getPrivateField(form, "roomTable");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JTextField priceField = getPrivateField(form, "priceField");
        JComboBox<RoomType> typeCombo = getPrivateField(form, "typeCombo");
        JButton loadBtn = findButtonByText(form.getContentPane(), "Load Selected");
        JButton updateBtn = findButtonByText(form.getContentPane(), "Update Room");

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        clickAndCaptureDialog(loadBtn);

        SwingUtilities.invokeAndWait(() -> {
            typeCombo.setSelectedItem(RoomType.DOUBLE);
            priceField.setText("3000");
        });
        assertNull(clickAndCaptureDialog(updateBtn));
        assertEquals(RoomType.DOUBLE, model.getValueAt(0, 1));
        assertEquals(3000, model.getValueAt(0, 3));
        assertEquals(3000, DataManager.getRooms().get(0).getPrice());

        SwingUtilities.invokeAndWait(() -> {
            table.setRowSelectionInterval(0, 0);
            priceField.setText("xyz");
        });
        assertEquals("Invalid price format", clickAndCaptureDialog(updateBtn));
        assertEquals(3000, DataManager.getRooms().get(0).getPrice());
    }

    @Test
    @DisplayName("TC-20: Delete selected room persists removal and verify table model behavior")
    void tc20_deleteRoomAndVerifyTableModel() throws Exception {
        ArrayList<Room> seed = new ArrayList<>();
        seed.add(new Room("401", RoomType.SINGLE, BedType.SINGLE, 1000));
        DataManager.save(seed, "rooms.dat");

        AtomicReference<RoomForm> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(trackFrame(new RoomForm())));
        RoomForm form = ref.get();

        JTable table = getPrivateField(form, "roomTable");
        DefaultTableModel model = getPrivateField(form, "tableModel");
        JButton delBtn = findButtonByText(form.getContentPane(), "Delete Selection");

        assertTrue(model.isCellEditable(0, 0), "DefaultTableModel cells are editable by default");

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        assertNull(clickAndCaptureDialog(delBtn));
        assertEquals(0, model.getRowCount());
        assertTrue(DataManager.getRooms().isEmpty());
    }
}
