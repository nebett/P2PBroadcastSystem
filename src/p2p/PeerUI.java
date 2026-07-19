package p2p;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PeerUI extends JFrame {

    private final int peerId;
    private final PeerInfo currentPeer;

    private JTextField txtSearchFile;
    private JTextField txtUploadFile;

    private JTable tablePeers;
    private JTable tableResult;
    private JTable tableLocalFiles;

    private JTextArea txtLog;
    private JLabel lblTotalConnected;

    private File selectedUploadFile;
    private PeerServer peerServer;
    private Timer statusTimer;

    private final Color PRIMARY = new Color(37, 99, 235);
    private final Color PRIMARY_DARK = new Color(29, 78, 216);
    private final Color BG = new Color(245, 247, 250);
    private final Color CARD = Color.WHITE;
    private final Color BORDER = new Color(220, 226, 235);
    private final Color TEXT = new Color(30, 41, 59);
    private final Color MUTED = new Color(100, 116, 139);
    private final Color GREEN = new Color(22, 163, 74);
    private final Color RED = new Color(220, 38, 38);
    private final Color ORANGE = new Color(217, 119, 6);

    public PeerUI(int peerId) {
        this.peerId = peerId;
        this.currentPeer = PeerConfig.getPeerById(peerId);

        FileManager.createPeerFolder(peerId);

        setupLookAndFeel();

        setTitle("P2P Broadcast System - Peer " + peerId);
        setSize(1150, 780);
        setMinimumSize(new Dimension(1050, 700));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        initComponents();

        startPeerServer();

        addLog("Sistem siap sebagai Peer " + peerId + " pada port " + currentPeer.getPort());
        addLog("Folder lokal aktif: " + FileManager.getPeerFolder(peerId).getAbsolutePath());

        refreshPeerStatus();
        startAutoRefreshStatus();
    }

    private void setupLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            UIManager.put("TabbedPane.selected", Color.WHITE);
            UIManager.put("TabbedPane.contentAreaColor", BG);
        } catch (Exception ignored) {
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        JPanel headerPanel = createHeaderPanel();

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));

        JPanel searchPanel = createSearchPanel();
        JPanel uploadPanel = createUploadPanel();

        tabbedPane.addTab("Search", searchPanel);
        tabbedPane.addTab("Upload", uploadPanel);

        add(headerPanel, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            BorderFactory.createEmptyBorder(16, 20, 16, 20)
    ));

        JLabel title = new JLabel("P2P Broadcast System - Peer " + peerId);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT);

        JLabel subtitle = new JLabel("Unstructured Peer-to-Peer File Search");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        JPanel titlePanel = new JPanel(new GridLayout(2, 1));
        titlePanel.setBackground(Color.WHITE);
        titlePanel.add(title);
        titlePanel.add(subtitle);

        header.add(titlePanel, BorderLayout.WEST);

        return header;
    }
    private JPanel createSearchPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(12, 12));
        mainPanel.setBackground(BG);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel leftPanel = createLeftPanel();
        JPanel centerPanel = createCenterSearchPanel();
        JPanel logPanel = createLogPanel();

        mainPanel.add(leftPanel, BorderLayout.WEST);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(logPanel, BorderLayout.SOUTH);

        return mainPanel;
    }

    private JPanel createLeftPanel() {
        JPanel leftPanel = new JPanel(new BorderLayout(10, 10));
        leftPanel.setPreferredSize(new Dimension(285, 0));
        leftPanel.setBackground(BG);

        JPanel infoPanel = createCardPanel("Peer Information");
        infoPanel.setLayout(new GridLayout(4, 2, 8, 10));

        infoPanel.add(label("Peer ID"));
        infoPanel.add(value(": Peer " + currentPeer.getId()));

        infoPanel.add(label("IP Address"));
        infoPanel.add(value(": " + currentPeer.getIp()));

        infoPanel.add(label("Port"));
        infoPanel.add(value(": " + currentPeer.getPort()));

        infoPanel.add(label("Status"));
        JLabel statusValue = value(": ● Online");
        statusValue.setForeground(GREEN);
        infoPanel.add(statusValue);

        JPanel peerPanel = createCardPanel("Connected Peers");
        peerPanel.setLayout(new BorderLayout(8, 8));

        String[] peerColumns = {"Status", "Peer ID", "Alamat:Port"};
        DefaultTableModel peerModel = new DefaultTableModel(peerColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablePeers = new JTable(peerModel);
        applyTableStyle(tablePeers, 0);

        JScrollPane peerScroll = new JScrollPane(tablePeers);
        peerPanel.add(peerScroll, BorderLayout.CENTER);

        JButton btnRefresh = createButton("Refresh Status", false);
        btnRefresh.addActionListener(e -> refreshPeerStatus());

        lblTotalConnected = new JLabel("Total Connected: 0/5");
        lblTotalConnected.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTotalConnected.setForeground(PRIMARY);

        JPanel peerBottom = new JPanel(new BorderLayout());
        peerBottom.setBackground(CARD);
        peerBottom.add(lblTotalConnected, BorderLayout.WEST);
        peerBottom.add(btnRefresh, BorderLayout.EAST);

        peerPanel.add(peerBottom, BorderLayout.SOUTH);

        leftPanel.add(infoPanel, BorderLayout.NORTH);
        leftPanel.add(peerPanel, BorderLayout.CENTER);

        return leftPanel;
    }

    private JPanel createCenterSearchPanel() {
        JPanel centerPanel = new JPanel(new BorderLayout(12, 12));
        centerPanel.setBackground(BG);

        JPanel inputPanel = createCardPanel("Pencarian File");
        inputPanel.setLayout(new BorderLayout(12, 12));

        JLabel lblFile = label("Nama File:");
        txtSearchFile = new JTextField();
        txtSearchFile.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtSearchFile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        JButton btnSearch = createButton("Search", false);
        btnSearch.setPreferredSize(new Dimension(140, 42));
        btnSearch.addActionListener(e -> searchFileRealBroadcast());

        inputPanel.add(lblFile, BorderLayout.WEST);
        inputPanel.add(txtSearchFile, BorderLayout.CENTER);
        inputPanel.add(btnSearch, BorderLayout.EAST);

        JPanel resultPanel = createCardPanel("Hasil Pencarian");
        resultPanel.setLayout(new BorderLayout());

        String[] resultColumns = {"Nama File", "Pemilik", "Alamat", "Status"};
        DefaultTableModel resultModel = new DefaultTableModel(resultColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableResult = new JTable(resultModel);
        applyTableStyle(tableResult, 3);

        JScrollPane resultScroll = new JScrollPane(tableResult);
        resultPanel.add(resultScroll, BorderLayout.CENTER);

        JButton btnDownload = createButton("Download", false);
        btnDownload.addActionListener(e -> downloadSelectedFile());

        JPanel downloadPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        downloadPanel.setBackground(CARD);
        downloadPanel.add(btnDownload);

        resultPanel.add(downloadPanel, BorderLayout.SOUTH);

        JPanel uploadPreviewPanel = createCardPanel("Upload (Preview)");
        uploadPreviewPanel.setLayout(new BorderLayout(10, 10));

        txtUploadFile = new JTextField();
        txtUploadFile.setEditable(false);
        txtUploadFile.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtUploadFile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));

        JButton btnChoose = createButton("Pilih File", false);
        JButton btnSave = createButton("Simpan Lokal", false);

        btnChoose.addActionListener(e -> chooseUploadFile());
        btnSave.addActionListener(e -> saveUploadFileToLocal());

        JPanel uploadInput = new JPanel(new BorderLayout(10, 10));
        uploadInput.setBackground(CARD);
        uploadInput.add(label("File untuk diunggah:"), BorderLayout.WEST);
        uploadInput.add(txtUploadFile, BorderLayout.CENTER);

        JPanel uploadButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        uploadButtonPanel.setBackground(CARD);
        uploadButtonPanel.add(btnChoose);
        uploadButtonPanel.add(btnSave);

        uploadPreviewPanel.add(uploadInput, BorderLayout.CENTER);
        uploadPreviewPanel.add(uploadButtonPanel, BorderLayout.EAST);

        centerPanel.add(inputPanel, BorderLayout.NORTH);
        centerPanel.add(resultPanel, BorderLayout.CENTER);
        centerPanel.add(uploadPreviewPanel, BorderLayout.SOUTH);

        return centerPanel;
    }

    private JPanel createLogPanel() {
        JPanel logPanel = createCardPanel("Log");
        logPanel.setLayout(new BorderLayout());
        logPanel.setPreferredSize(new Dimension(0, 180));

        txtLog = new JTextArea();
        txtLog.setEditable(false);
        txtLog.setFont(new Font("Consolas", Font.PLAIN, 13));
        txtLog.setBackground(new Color(248, 250, 252));
        txtLog.setForeground(TEXT);
        txtLog.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JScrollPane scrollPane = new JScrollPane(txtLog);
        logPanel.add(scrollPane, BorderLayout.CENTER);

        return logPanel;
    }

    private JPanel createUploadPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topPanel = createCardPanel("Informasi Folder Lokal");
        topPanel.setLayout(new GridLayout(2, 1, 5, 5));

        JLabel title = new JLabel("Daftar File Lokal Peer " + peerId);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT);

        JLabel folderPath = new JLabel("Folder: " + FileManager.getPeerFolder(peerId).getAbsolutePath());
        folderPath.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        folderPath.setForeground(MUTED);

        topPanel.add(title);
        topPanel.add(folderPath);

        JPanel tablePanel = createCardPanel("File Lokal");
        tablePanel.setLayout(new BorderLayout());

        String[] columns = {"Nama File", "Ukuran"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableLocalFiles = new JTable(model);
        applyTableStyle(tableLocalFiles, -1);

        JScrollPane scrollPane = new JScrollPane(tableLocalFiles);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        JButton btnRefresh = createButton("Refresh File Lokal", true);
        btnRefresh.addActionListener(e -> refreshLocalFiles());

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(tablePanel, BorderLayout.CENTER);
        panel.add(btnRefresh, BorderLayout.SOUTH);

        refreshLocalFiles();

        return panel;
    }

    private JPanel createCardPanel(String title) {
        JPanel panel = new JPanel();
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(BORDER),
                        title
                ),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        return panel;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(TEXT);
        return label;
    }

    private JLabel value(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(TEXT);
        return label;
    }

    private JButton createButton(String text, boolean primary) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        button.setOpaque(true);
        button.setContentAreaFilled(true);

        if (primary) {
        button.setBackground(PRIMARY);
        button.setForeground(Color.WHITE);
        } else {
        button.setBackground(new Color(241, 245, 249));
        button.setForeground(TEXT);
    }

        return button;
    }
    private void applyTableStyle(JTable table, int statusColumn) {
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setGridColor(BORDER);
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT);
        table.setShowGrid(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(TEXT);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column
            ) {
                Component component = super.getTableCellRendererComponent(
                        table,
                        value,
                        isSelected,
                        hasFocus,
                        row,
                        column
                );

                if (!isSelected) {
                    component.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                }

                component.setForeground(TEXT);
                setFont(new Font("Segoe UI", Font.PLAIN, 13));

                if (column == statusColumn && value != null) {
                    String text = value.toString().toLowerCase();

                    if (text.contains("online") || text.contains("tersedia") || text.contains("found")) {
                        component.setForeground(GREEN);
                        setFont(new Font("Segoe UI", Font.BOLD, 13));
                    } else if (text.contains("offline") || text.contains("tidak")) {
                        component.setForeground(RED);
                        setFont(new Font("Segoe UI", Font.BOLD, 13));
                    } else {
                        component.setForeground(ORANGE);
                    }
                }

                return component;
            }
        });
    }

    private void startPeerServer() {
        peerServer = new PeerServer(peerId, this);
        peerServer.start();
    }

    private void startAutoRefreshStatus() {
        statusTimer = new Timer(6000, e -> refreshPeerStatus());
        statusTimer.setInitialDelay(1500);
        statusTimer.start();
    }

    private void refreshPeerStatus() {
        Thread statusThread = new Thread(() -> {
            List<Object[]> rows = new ArrayList<>();
            int onlineCount = 0;

            for (PeerInfo peer : PeerConfig.getAllPeers()) {
                boolean online;

                if (peer.getId() == peerId) {
                    online = true;
                } else {
                    online = PeerClient.isPeerOnline(peer);
                }

                if (online) {
                    onlineCount++;
                }

                rows.add(new Object[]{
                        online ? "● Online" : "● Offline",
                        "Peer " + peer.getId(),
                        peer.getAddress()
                });
            }

            int finalOnlineCount = onlineCount;

            SwingUtilities.invokeLater(() -> {
                DefaultTableModel model = (DefaultTableModel) tablePeers.getModel();
                model.setRowCount(0);

                for (Object[] row : rows) {
                    model.addRow(row);
                }

                lblTotalConnected.setText("Total Connected: " + finalOnlineCount + "/" + PeerConfig.getAllPeers().size());
            });
        });

        statusThread.start();
    }

    private void chooseUploadFile() {
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            selectedUploadFile = fileChooser.getSelectedFile();
            txtUploadFile.setText(selectedUploadFile.getAbsolutePath());

            addLog("File dipilih untuk upload lokal: " + selectedUploadFile.getName());
        }
    }

    private void saveUploadFileToLocal() {
        if (selectedUploadFile == null) {
            JOptionPane.showMessageDialog(this, "Pilih file terlebih dahulu.");
            return;
        }

        try {
            File savedFile = FileManager.saveToLocal(peerId, selectedUploadFile);

            addLog("File berhasil disimpan lokal di Peer " + peerId + ": " + savedFile.getName());
            addLog("Lokasi file: " + savedFile.getAbsolutePath());

            JOptionPane.showMessageDialog(this, "File berhasil disimpan lokal.");

            selectedUploadFile = null;
            txtUploadFile.setText("");

            refreshLocalFiles();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan file: " + e.getMessage());
            addLog("ERROR upload lokal: " + e.getMessage());
        }
    }

    private void refreshLocalFiles() {
        if (tableLocalFiles == null) {
            return;
        }

        DefaultTableModel model = (DefaultTableModel) tableLocalFiles.getModel();
        model.setRowCount(0);

        File[] files = FileManager.getLocalFiles(peerId);

        for (File file : files) {
            model.addRow(new Object[]{
                    file.getName(),
                    FileManager.formatSize(file.length())
            });
        }
    }

    private void searchFileRealBroadcast() {
        String fileName = txtSearchFile.getText().trim();

        if (fileName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama file tidak boleh kosong.");
            return;
        }

        DefaultTableModel model = (DefaultTableModel) tableResult.getModel();
        model.setRowCount(0);

        addLog("Mulai pencarian file: " + fileName);
        addLog("Broadcast request dikirim ke seluruh peer...");

        if (FileManager.hasFile(peerId, fileName)) {
            model.addRow(new Object[]{
                    fileName,
                    "Peer " + currentPeer.getId() + " (Lokal)",
                    currentPeer.getAddress(),
                    "Tersedia di lokal"
            });

            addLog("File ditemukan di folder lokal Peer " + peerId + ": " + fileName);
        }

        Thread searchThread = new Thread(() -> {
            PeerClient.broadcastSearch(peerId, fileName, this);
            addLogFromThread("Broadcast search selesai.");
            refreshPeerStatus();
        });

        searchThread.start();
    }

    private void downloadSelectedFile() {
    int selectedRow = tableResult.getSelectedRow();

    if (selectedRow == -1) {
        JOptionPane.showMessageDialog(this, "Pilih file dari tabel hasil pencarian terlebih dahulu.");
        return;
    }

    int modelRow = tableResult.convertRowIndexToModel(selectedRow);
    DefaultTableModel model = (DefaultTableModel) tableResult.getModel();

    String fileName = model.getValueAt(modelRow, 0).toString();
    String owner = model.getValueAt(modelRow, 1).toString();
    String address = model.getValueAt(modelRow, 2).toString();
    String status = model.getValueAt(modelRow, 3).toString();

    if (!status.toLowerCase().contains("tersedia")) {
        JOptionPane.showMessageDialog(this, "File ini tidak tersedia untuk didownload.");
        return;
    }

    if (owner.toLowerCase().contains("lokal") || address.equals(currentPeer.getAddress())) {
        JOptionPane.showMessageDialog(this, "File sudah ada di folder lokal peer ini.");
        return;
    }

    addLog("Memulai download file dari " + owner + ": " + fileName);

    Thread downloadThread = new Thread(() -> {
        boolean success = PeerClient.downloadFile(peerId, fileName, address, this);

        if (success) {
            refreshLocalFilesFromThread();

            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, "Download berhasil. File tersimpan di folder lokal Peer " + peerId + ".");
            });
        } else {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, "Download gagal. Cek log untuk detail.");
            });
        }
    });

    downloadThread.start();
    }

    public void refreshLocalFilesFromThread() {
    SwingUtilities.invokeLater(() -> refreshLocalFiles());
    }
    
    public void addLogFromThread(String message) {
        SwingUtilities.invokeLater(() -> addLog(message));
    }

    public boolean askDownloadPermission(int requesterId, String fileName) {
        final boolean[] result = new boolean[1];

        try {
            // invokeAndWait bikin thread server ini NUNGGU sampai user
            // klik Yes/No di dialog, baru lanjut ke baris berikutnya.
            SwingUtilities.invokeAndWait(() -> {
                int choice = JOptionPane.showConfirmDialog(
                        this,
                        "Peer " + requesterId + " ingin mendownload file:\n\"" + fileName + "\"\n\nIzinkan?",
                        "Permintaan Download - Peer " + peerId,
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                );

                result[0] = (choice == JOptionPane.YES_OPTION);
            });
        } catch (Exception e) {
            // Kalau dialog gagal ditampilkan (misal aplikasi lagi nutup),
            // default-nya tolak demi keamanan.
            result[0] = false;
        }

        return result[0];
    }

    public void addSearchResultFromThread(String fileName, String owner, String address, String status) {
        SwingUtilities.invokeLater(() -> {
            DefaultTableModel model = (DefaultTableModel) tableResult.getModel();

            model.addRow(new Object[]{
                    fileName,
                    owner,
                    address,
                    status
            });
        });
    }

    private void addLog(String message) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        txtLog.append("[" + time + "] " + message + "\n");
        txtLog.setCaretPosition(txtLog.getDocument().getLength());
    }
}