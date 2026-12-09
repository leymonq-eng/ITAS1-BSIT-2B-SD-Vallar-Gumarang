package com.mycompany.studyhive;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;

/**
 * Main Java Swing window for StudyHive.
 * Provides the Home hub (Join/Create + Study Profile with animal avatars and '+' custom image picker)
 * and the Session workspace (Left search/filter/board, Center live stream with centered notices and
 * status colors, Right connection status with session/joined timers and activity log).
 */
public class StudyHiveUI extends JFrame implements HiveListener {

    /**
     * Lets this file be run directly; startup is handled by Main below.
     */
    public static void main(String[] args) {
        Main.main(args);
    }

    // [MODIFIABLE UI COLOR CONSTANTS] Adjust colors to refine the vintage coffee-cream look.
    private static final Color BG_CREAM_BROWN = new Color(0xEC, 0xE0, 0xD1);
    private static final Color CARD_LATTE = new Color(0xF5, 0xEE, 0xE4);
    private static final Color PANEL_MOCHA = new Color(0xE3, 0xD5, 0xC3);
    private static final Color BTN_BROWN = new Color(0x8C, 0x62, 0x39);
    private static final Color BTN_BROWN_HOVER = new Color(0x73, 0x4E, 0x2B);
    private static final Color OUTLINE_DARK = new Color(0x3B, 0x23, 0x14);
    private static final Color TEXT_ESPRESSO = new Color(0x2B, 0x1A, 0x10);
    private static final Color TEXT_MUTED = new Color(0x68, 0x4F, 0x3E);

    // [MODIFIABLE ENTRY HIGHLIGHT COLORS]
    // NOTE: Subtle warm honey tint (not overly bright/glaring)
    // QUESTION (open): Solid red
    // QUESTION (responded & marked right/resolved): Solid green
    private static final Color NOTE_GLOW_BG = new Color(0xF6, 0xE2, 0xB3);
    private static final Color QUESTION_RED_BG = new Color(0xD9, 0x43, 0x36);
    private static final Color QUESTION_GREEN_BG = new Color(0x3E, 0x8E, 0x55);

    private static final String STREAM_TIP_HTML =
            "<div style='font-family:SansSerif;color:#684F3E;text-align:center;padding:6px;'>"
            + "<i>Tip: Type /help for commands (/name &lt;newname&gt;, /exit, /help). "
            + "Click any shared image to preview.</i></div>";

    private static final String CARD_HOME = "HOME";
    private static final String CARD_SESSION = "SESSION";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootCards = new JPanel(cardLayout);

    // Home screen components
    private JLabel homeLogoBadge;
    private JLabel bigAvatarBadge;
    private final List<JToggleButton> avatarButtons = new ArrayList<>();
    private JTextField nicknameField;
    private JTextField deviceIpField;
    private JTextField defaultPortField;
    private JTextField joinIpField;
    private JTextField joinPortField;
    private JLabel homeFooterStatus;

    // Session header components
    private JLabel sessionBannerLabel;
    private JLabel sessionLogoBadge;
    private JLabel topRightAvatarBadge;

    // Left column components (Search, Filter, Board List, Actions)
    private JTextField keywordSearchField;
    private JComboBox<String> categoryFilterCombo;
    private final DefaultListModel<StudyModels.BoardEntry> boardListModel = new DefaultListModel<>();
    private JList<StudyModels.BoardEntry> boardJList;
    private JButton respondQuestionBtn;
    private JButton markResolvedBtn;
    private JButton saveMediaFileBtn;

    // Center column components (Live Study Stream + Composer)
    private JTextPane chatStreamPane;
    private HTMLEditorKit htmlKit;
    private HTMLDocument htmlDoc;
    private JCheckBox tagNoteCheck;
    private JCheckBox tagQuestionCheck;
    private JTextField messageInputField;
    private JButton attachDocBtn;
    private JButton attachImageBtn;
    private JButton sendBtn;

    // Right column components (Connection Status + Timers, Online Peers, Activity Log)
    private JTextArea connectionStatusArea;
    private final DefaultListModel<String> onlinePeersModel = new DefaultListModel<>();
    private JList<String> onlinePeersList;
    private JTextArea activityLogArea;

    // Session & timer state
    private StudyServer embeddedServer;
    private StudyClient client;
    private String currentNick = "";
    private String currentAvatar = "CAT";
    private boolean isHosting = false;
    private String activeHostIp = "127.0.0.1";
    private int activePort = StudyModels.DEFAULT_PORT;

    private long sessionElapsedSeconds = 0L;
    private long joinedElapsedSeconds = 0L;
    private final Timer sessionTimer;

    private final List<StudyModels.BoardEntry> allEntries = new ArrayList<>();
    private final Map<String, StudyModels.BoardEntry> entriesById = new HashMap<>();

    /**
     * Builds the StudyHive frame, initializes timers and views, and binds window close cleanup.
     */
    public StudyHiveUI() {
        // Dark text on light buttons so Open / Cancel in file choosers stay readable.
        // Set here so it applies whichever main class launches the window.
        UIManager.put("Button.background", CARD_LATTE);
        UIManager.put("Button.foreground", TEXT_ESPRESSO);

        setTitle("StudyHive");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1140, 720));
        setPreferredSize(new Dimension(1280, 790));
        getContentPane().setBackground(BG_CREAM_BROWN);

        sessionTimer = new Timer(1000, e -> {
                sessionElapsedSeconds++;
                if (!isHosting) {
                    joinedElapsedSeconds++;
                }
                updateConnectionStatusBox();
        });

        rootCards.setBackground(BG_CREAM_BROWN);
        rootCards.add(buildHomeView(), CARD_HOME);
        rootCards.add(buildSessionView(), CARD_SESSION);

        setContentPane(rootCards);
        pack();
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    if (client != null && !confirmLeave("Exit StudyHive")) return;
                    cleanupSession();
                    dispose();
                    System.exit(0);
                }
        });
    }

    /**
     * Resolves a calligraphy/display font with safe fallbacks across operating systems.
     */
    private Font getApricotOrCalligraphyFont(float size) {
        // [MODIFIABLE DISPLAY FONT] Add or reorder preferred title font names here.
        String[] fontCandidates = {
            "Apricot", "Lucida Calligraphy", "Segoe Script", "Brush Script MT", "Georgia"
        };
        for (String name : fontCandidates) {
            Font f = new Font(name, name.equals("Georgia") ? (Font.BOLD | Font.ITALIC) : Font.BOLD, Math.round(size));
            if (f.getFamily().equalsIgnoreCase(name)) {
                return f.deriveFont(size);
            }
        }
        return new Font("Serif", Font.BOLD | Font.ITALIC, Math.round(size));
    }

    /**
     * Creates a dark-outlined card border with inner padding.
     */
    private Border createOutlinedCardBorder(int top, int left, int bottom, int right) {
        return new CompoundBorder(
                    new LineBorder(OUTLINE_DARK, 1, false),
            new EmptyBorder(top, left, bottom, right)
        );
    }

    /**
     * Creates a styled text field matching the vintage cream-brown and dark-outline theme.
     */
    private JTextField createVintageTextField(String text, int cols) {
        JTextField tf = new JTextField(text, cols);
        tf.setBackground(CARD_LATTE);
        tf.setForeground(TEXT_ESPRESSO);
        tf.setCaretColor(OUTLINE_DARK);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(new CompoundBorder(
                        new LineBorder(OUTLINE_DARK, 1, false),
                new EmptyBorder(6, 9, 6, 9)
        ));
        return tf;
    }

    /**
     * Creates an empty text field that shows faded guiding text until the user types.
     */
    private JTextField createGuidedTextField(String guide, int cols) {
        JTextField tf = new JTextField("", cols) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (!getText().isEmpty()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(0x9A, 0x85, 0x74));
                g2.setFont(getFont().deriveFont(Font.ITALIC));
                int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
                g2.drawString(guide, getInsets().left, y);
                g2.dispose();
            }
        };
        // Same look as the other themed fields
        JTextField style = createVintageTextField("", cols);
        tf.setBackground(style.getBackground());
        tf.setForeground(style.getForeground());
        tf.setCaretColor(style.getCaretColor());
        tf.setFont(style.getFont());
        tf.setBorder(style.getBorder());
        return tf;
    }

    /**
     * Creates a rounded vintage brown button with hover/press states and dark outline.
     */
    private JButton createVintageButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(new Color(0xB5, 0x9C, 0x84));
                } else if (getModel().isPressed()) {
                    g2.setColor(BTN_BROWN_HOVER.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(BTN_BROWN_HOVER);
                } else {
                    g2.setColor(BTN_BROWN);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(OUTLINE_DARK);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setForeground(BG_CREAM_BROWN);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        return btn;
    }

    // =========================================================================
    // HOME VIEW
    // =========================================================================

    /**
     * Builds the Home view with the Join/Create session hub on the left and Study Profile on the right.
     */
    private JPanel buildHomeView() {
        JPanel container = new JPanel(new GridBagLayout());
        container.setBackground(BG_CREAM_BROWN);
        container.setBorder(new EmptyBorder(18, 18, 18, 18));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        JPanel leftHubPanel = buildHomeSessionHubPanel();
        gbc.gridx = 0;
        gbc.weightx = 0.72;
        gbc.insets = new Insets(0, 0, 0, 12);
        container.add(leftHubPanel, gbc);

        JPanel rightProfilePanel = buildHomeProfileSidebar();
        gbc.gridx = 1;
        gbc.weightx = 0.28;
        gbc.insets = new Insets(0, 12, 0, 0);
        container.add(rightProfilePanel, gbc);

        return container;
    }

    /**
     * Builds the central Join Session / Create a Session hub with StudyHive logo and title.
     */
    private JPanel buildHomeSessionHubPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(CARD_LATTE);
        panel.setBorder(createOutlinedCardBorder(24, 28, 24, 28));

        JPanel centerStack = new JPanel();
        centerStack.setLayout(new BoxLayout(centerStack, BoxLayout.Y_AXIS));
        centerStack.setBackground(CARD_LATTE);

        // [MODIFIABLE HOME LOGO SIZE] Adjust (64, 64) if you want a larger or smaller logo badge.
        homeLogoBadge = new JLabel(StudyModels.createStudyHiveLogoIcon(64, 64), SwingConstants.CENTER);
        homeLogoBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel("StudyHive", SwingConstants.CENTER);
        titleLabel.setFont(getApricotOrCalligraphyFont(54f));
        titleLabel.setForeground(OUTLINE_DARK);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel taglineLabel = new JLabel("A cozy place for studyholics", SwingConstants.CENTER);
        taglineLabel.setFont(new Font("Georgia", Font.ITALIC, 16));
        taglineLabel.setForeground(TEXT_MUTED);
        taglineLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel joinCard = new JPanel();
        joinCard.setLayout(new BoxLayout(joinCard, BoxLayout.Y_AXIS));
        joinCard.setBackground(PANEL_MOCHA);
        joinCard.setBorder(createOutlinedCardBorder(18, 22, 18, 22));
        joinCard.setMaximumSize(new Dimension(440, 220));
        joinCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel joinForm = new JPanel(new GridBagLayout());
        joinForm.setBackground(PANEL_MOCHA);
        GridBagConstraints fg = new GridBagConstraints();
        fg.insets = new Insets(5, 6, 5, 6);
        fg.fill = GridBagConstraints.HORIZONTAL;

        JLabel ipLbl = new JLabel("IP Address:");
        ipLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        ipLbl.setForeground(TEXT_ESPRESSO);
        fg.gridx = 0; fg.gridy = 0; fg.weightx = 0.32;
        joinForm.add(ipLbl, fg);

        joinIpField = createGuidedTextField("Enter host IP address", 16);
        fg.gridx = 1; fg.gridy = 0; fg.weightx = 0.68;
        joinForm.add(joinIpField, fg);

        JLabel portLbl = new JLabel("Server Port:");
        portLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        portLbl.setForeground(TEXT_ESPRESSO);
        fg.gridx = 0; fg.gridy = 1; fg.weightx = 0.32;
        joinForm.add(portLbl, fg);

        joinPortField = createGuidedTextField("Enter server port", 16);
        fg.gridx = 1; fg.gridy = 1; fg.weightx = 0.68;
        joinForm.add(joinPortField, fg);

        JButton joinSessionBtn = createVintageButton("Join Session");
        joinSessionBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        joinSessionBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        joinSessionBtn.addActionListener(e -> handleJoinSession());

        joinCard.add(joinForm);
        joinCard.add(Box.createVerticalStrut(12));
        joinCard.add(joinSessionBtn);

        JPanel orRow = new JPanel(new GridBagLayout());
        orRow.setBackground(CARD_LATTE);
        orRow.setMaximumSize(new Dimension(440, 30));
        orRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        GridBagConstraints og = new GridBagConstraints();
        og.fill = GridBagConstraints.HORIZONTAL;
        og.weightx = 1.0;
        JSeparator sep1 = new JSeparator();
        sep1.setForeground(OUTLINE_DARK);
        orRow.add(sep1, og);

        og.weightx = 0;
        og.insets = new Insets(0, 12, 0, 12);
        JLabel orLabel = new JLabel("OR");
        orLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        orLabel.setForeground(TEXT_MUTED);
        orRow.add(orLabel, og);

        og.weightx = 1.0;
        og.insets = new Insets(0, 0, 0, 0);
        JSeparator sep2 = new JSeparator();
        sep2.setForeground(OUTLINE_DARK);
        orRow.add(sep2, og);
        JButton createSessionBtn = createVintageButton("Create a Session");
        createSessionBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        createSessionBtn.setMaximumSize(new Dimension(440, 44));
        createSessionBtn.setPreferredSize(new Dimension(440, 44));
        createSessionBtn.addActionListener(e -> handleCreateSession());

        centerStack.add(homeLogoBadge);
        centerStack.add(Box.createVerticalStrut(8));
        centerStack.add(titleLabel);
        centerStack.add(Box.createVerticalStrut(4));
        centerStack.add(taglineLabel);
        centerStack.add(Box.createVerticalStrut(24));
        centerStack.add(joinCard);
        centerStack.add(Box.createVerticalStrut(16));
        centerStack.add(orRow);
        centerStack.add(Box.createVerticalStrut(16));
        centerStack.add(createSessionBtn);

        panel.add(centerStack);
        return panel;
    }

    /**
     * Builds the right-side Study Profile panel with animal avatars, '+' custom image button, and IP/port fields.
     */
    private JPanel buildHomeProfileSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(10, 10));
        sidebar.setBackground(PANEL_MOCHA);
        sidebar.setBorder(createOutlinedCardBorder(18, 18, 14, 18));

        JPanel topSection = new JPanel();
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));
        topSection.setBackground(PANEL_MOCHA);

        JLabel heading = new JLabel("Your Study Profile", SwingConstants.CENTER);
        heading.setFont(new Font("Georgia", Font.BOLD, 18));
        heading.setForeground(TEXT_ESPRESSO);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);

        bigAvatarBadge = new JLabel(StudyModels.createAvatarIcon(currentAvatar, 84), SwingConstants.CENTER);
        bigAvatarBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
        bigAvatarBadge.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bigAvatarBadge.setToolTipText("Click to enlarge");
        bigAvatarBadge.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showLargeAvatar();
            }
        });

        // Animal avatar row + '+' button to pick a custom image
        JPanel avatarRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        avatarRow.setBackground(PANEL_MOCHA);
        avatarRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        ButtonGroup group = new ButtonGroup();
        avatarButtons.clear();
        for (String animal : StudyModels.ANIMAL_AVATARS) {
            JToggleButton tb = new JToggleButton(StudyModels.createAvatarIcon(animal, 30));
            tb.setToolTipText(animal);
            tb.setPreferredSize(new Dimension(38, 38));
            tb.setBackground(CARD_LATTE);
            tb.setFocusPainted(false);
            tb.setBorder(new LineBorder(OUTLINE_DARK, animal.equals(currentAvatar) ? 2 : 1, false));
            tb.setSelected(animal.equals(currentAvatar));
            tb.addActionListener(e -> {
                    currentAvatar = animal;
                    updateAvatarDisplays();
                    for (JToggleButton b : avatarButtons) {
                        b.setBorder(new LineBorder(OUTLINE_DARK, b.isSelected() ? 2 : 1, false));
                    }
                    showLargeAvatar();
            });
            group.add(tb);
            avatarButtons.add(tb);
            avatarRow.add(tb);
        }

        // '+' button to choose a custom image file for the user's avatar
        JButton plusImageBtn = createVintageButton("+");
        plusImageBtn.setToolTipText("Choose a custom picture for your avatar");
        plusImageBtn.setPreferredSize(new Dimension(38, 38));
        plusImageBtn.setBorder(new EmptyBorder(4, 8, 4, 8));
        plusImageBtn.addActionListener(e -> handleUploadCustomAvatar());
        avatarRow.add(plusImageBtn);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(PANEL_MOCHA);
        formPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel nickLbl = new JLabel("Username / Nickname:");
        nickLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        nickLbl.setForeground(TEXT_ESPRESSO);
        nickLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        nicknameField = createGuidedTextField("Enter your nickname", 16);
        nicknameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        nicknameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton saveProfileBtn = createVintageButton("Save");
        saveProfileBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        saveProfileBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveProfileBtn.addActionListener(e -> confirmSaveProfile());

        JLabel devIpLbl = new JLabel("Device IP Address:");
        devIpLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        devIpLbl.setForeground(TEXT_ESPRESSO);
        devIpLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        String detectedIp = StudyModels.detectLocalIp();
        deviceIpField = createVintageTextField(detectedIp, 16);
        deviceIpField.setEditable(false);
        deviceIpField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        deviceIpField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel defPortLbl = new JLabel("Default Port:");
        defPortLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        defPortLbl.setForeground(TEXT_ESPRESSO);
        defPortLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        defaultPortField = createGuidedTextField("Port to host (e.g. 5000)", 16);
        defaultPortField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        defaultPortField.setAlignmentX(Component.LEFT_ALIGNMENT);

        formPanel.add(nickLbl);
        formPanel.add(Box.createVerticalStrut(4));
        formPanel.add(nicknameField);
        formPanel.add(Box.createVerticalStrut(8));
        formPanel.add(saveProfileBtn);
        formPanel.add(Box.createVerticalStrut(12));
        formPanel.add(devIpLbl);
        formPanel.add(Box.createVerticalStrut(4));
        formPanel.add(deviceIpField);
        formPanel.add(Box.createVerticalStrut(8));
        formPanel.add(defPortLbl);
        formPanel.add(Box.createVerticalStrut(4));
        formPanel.add(defaultPortField);

        topSection.add(heading);
        topSection.add(Box.createVerticalStrut(10));
        topSection.add(bigAvatarBadge);
        topSection.add(Box.createVerticalStrut(10));
        topSection.add(avatarRow);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(formPanel);

        homeFooterStatus = new JLabel("Pick an animal or click '+' to select your own picture.");
        homeFooterStatus.setFont(new Font("SansSerif", Font.ITALIC, 11));
        homeFooterStatus.setForeground(TEXT_MUTED);

        sidebar.add(topSection, BorderLayout.NORTH);
        sidebar.add(homeFooterStatus, BorderLayout.SOUTH);
        return sidebar;
    }

    /**
     * Opens a file chooser for custom avatar images, center-crops to a 128x128 square,
     * and stores it as a Base64 custom avatar.
     */
    private void handleUploadCustomAvatar() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Image Files (*.png, *.jpg, *.jpeg)", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                BufferedImage original = ImageIO.read(file);
                if (original == null) {
                    JOptionPane.showMessageDialog(this, "Selected file is not a supported image.",
                        "Avatar Error", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                BufferedImage resized = showAvatarAdjustDialog(original);
                if (resized == null) return; // Cancelled

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(resized, "png", baos);
                currentAvatar = "CUSTOM:" + Base64.getEncoder().encodeToString(baos.toByteArray());

                for (JToggleButton b : avatarButtons) {
                    b.setSelected(false);
                    b.setBorder(new LineBorder(OUTLINE_DARK, 1, false));
                }
                updateAvatarDisplays();
                homeFooterStatus.setText("Selected custom image: " + file.getName());
            } catch (IOException | RuntimeException ex) {
                Warn.show(this, "Avatar Error", "Could not load the image.", ex);
            } catch (OutOfMemoryError ex) {
                Warn.show(this, "Avatar Error", "The picture is too large. Choose a smaller one.");
            }
        }
    }

    /**
     * Lets the user drag and zoom the picture inside a circle before setting it.
     * Returns the 128x128 result, or null if cancelled.
     */
    private BufferedImage showAvatarAdjustDialog(BufferedImage source) {
        final int view = 320;
        final double fit = (double) view / Math.min(source.getWidth(), source.getHeight());
        final double[] zoom = {1.0};
        final double[] offset = { // top-left corner of the scaled picture inside the view
            (view - source.getWidth() * fit) / 2, (view - source.getHeight() * fit) / 2
        };
        // Keeps the picture covering the whole frame
        Runnable clamp = () -> {
            double w = source.getWidth() * fit * zoom[0];
            double h = source.getHeight() * fit * zoom[0];
            offset[0] = Math.min(0, Math.max(view - w, offset[0]));
            offset[1] = Math.min(0, Math.max(view - h, offset[1]));
        };

        JPanel canvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(source, (int) Math.round(offset[0]), (int) Math.round(offset[1]),
                        (int) Math.round(source.getWidth() * fit * zoom[0]),
                        (int) Math.round(source.getHeight() * fit * zoom[0]), null);
                // Dim everything outside the circle
                java.awt.geom.Area shade = new java.awt.geom.Area(new java.awt.Rectangle(0, 0, view, view));
                shade.subtract(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(0, 0, view, view)));
                g2.setColor(new Color(0, 0, 0, 150));
                g2.fill(shade);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(1, 1, view - 3, view - 3);
                g2.dispose();
            }
        };
        canvas.setPreferredSize(new Dimension(view, view));
        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

        MouseAdapter drag = new MouseAdapter() {
            private java.awt.Point last;

            @Override
            public void mousePressed(MouseEvent e) {
                last = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (last == null) return;
                offset[0] += e.getX() - last.x;
                offset[1] += e.getY() - last.y;
                last = e.getPoint();
                clamp.run();
                canvas.repaint();
            }
        };
        canvas.addMouseListener(drag);
        canvas.addMouseMotionListener(drag);

        javax.swing.JSlider slider = new javax.swing.JSlider(100, 400, 100);
        slider.setBackground(CARD_LATTE);
        slider.addChangeListener(e -> {
            double next = slider.getValue() / 100.0;
            double ratio = next / zoom[0]; // zoom around the center of the frame
            offset[0] = view / 2.0 - (view / 2.0 - offset[0]) * ratio;
            offset[1] = view / 2.0 - (view / 2.0 - offset[1]) * ratio;
            zoom[0] = next;
            clamp.run();
            canvas.repaint();
        });
        canvas.addMouseWheelListener(e -> slider.setValue(slider.getValue() - e.getWheelRotation() * 10));

        JDialog dialog = new JDialog(this, "Adjust Profile Picture", true);
        final boolean[] accepted = {false};

        JButton setBtn = createVintageButton("Set Picture");
        setBtn.addActionListener(e -> {
            accepted[0] = true;
            dialog.dispose();
        });
        JButton cancelBtn = createVintageButton("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setBackground(CARD_LATTE);
        buttons.add(setBtn);
        buttons.add(cancelBtn);

        JLabel hint = new JLabel("Drag to move. Use the slider to zoom.", SwingConstants.CENTER);
        hint.setForeground(TEXT_ESPRESSO);

        JPanel south = new JPanel(new GridLayout(3, 1, 0, 6));
        south.setBackground(CARD_LATTE);
        south.add(hint);
        south.add(slider);
        south.add(buttons);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(CARD_LATTE);
        content.setBorder(new EmptyBorder(14, 14, 14, 14));
        content.add(canvas, BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true); // Waits here until the dialog closes

        if (!accepted[0]) return null;
        BufferedImage result = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.scale(128.0 / view, 128.0 / view);
        g2.translate(offset[0], offset[1]);
        g2.scale(fit * zoom[0], fit * zoom[0]);
        g2.drawImage(source, 0, 0, null);
        g2.dispose();
        return result;
    }

    /**
     * Shows the selected avatar enlarged in the center of the window.
     */
    private void showLargeAvatar() {
        JDialog dialog = new JDialog(this, "Your Avatar", true);

        JLabel picture = new JLabel(StudyModels.createAvatarIcon(currentAvatar, 320), SwingConstants.CENTER);
        JButton closeBtn = createVintageButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setBackground(CARD_LATTE);
        buttons.add(closeBtn);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(CARD_LATTE);
        content.setBorder(new EmptyBorder(18, 24, 12, 24));
        content.add(picture, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(closeBtn);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * Refreshes circular avatar icons across the Home profile and Session header.
     */
    private void updateAvatarDisplays() {
        bigAvatarBadge.setIcon(StudyModels.createAvatarIcon(currentAvatar, 84));
        if (topRightAvatarBadge != null) {
            topRightAvatarBadge.setIcon(StudyModels.createAvatarIcon(currentAvatar, 32));
        }
    }

    // =========================================================================
    // SESSION WORKSPACE VIEW
    // =========================================================================

    /**
     * Builds the Session workspace with header bar (logo + title + avatar) and 3 main columns.
     */
    private JPanel buildSessionView() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BG_CREAM_BROWN);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setBackground(PANEL_MOCHA);
        topBar.setBorder(createOutlinedCardBorder(8, 12, 8, 12));

        JButton backBtn = createVintageButton("< Leave");
        backBtn.addActionListener(e -> {
            if (confirmLeave("Leave Session")) leaveSession();
        });

        JPanel titleCluster = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        titleCluster.setBackground(PANEL_MOCHA);

        // [MODIFIABLE SESSION LOGO SIZE] Adjust (34, 34) for header logo badge sizing.
        sessionLogoBadge = new JLabel(StudyModels.createStudyHiveLogoIcon(34, 34));
        sessionBannerLabel = new JLabel("StudyHive — Session");
        sessionBannerLabel.setFont(getApricotOrCalligraphyFont(26f));
        sessionBannerLabel.setForeground(OUTLINE_DARK);

        titleCluster.add(sessionLogoBadge);
        titleCluster.add(sessionBannerLabel);

        topRightAvatarBadge = new JLabel(StudyModels.createAvatarIcon(currentAvatar, 32));
        topRightAvatarBadge.setToolTipText("Current Profile");
        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(titleCluster, BorderLayout.CENTER);
        topBar.add(topRightAvatarBadge, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        JPanel columnsPanel = new JPanel(new GridBagLayout());
        columnsPanel.setBackground(BG_CREAM_BROWN);
        GridBagConstraints cg = new GridBagConstraints();
        cg.gridy = 0;
        cg.fill = GridBagConstraints.BOTH;
        cg.weighty = 1.0;

        JPanel leftCol = buildLeftBoardColumn();
        cg.gridx = 0;
        cg.weightx = 0.25;
        cg.insets = new Insets(0, 0, 0, 8);
        columnsPanel.add(leftCol, cg);

        JPanel centerCol = buildCenterStreamColumn();
        cg.gridx = 1;
        cg.weightx = 0.49;
        cg.insets = new Insets(0, 4, 0, 4);
        columnsPanel.add(centerCol, cg);

        JPanel rightCol = buildRightStatusColumn();
        cg.gridx = 2;
        cg.weightx = 0.26;
        cg.insets = new Insets(0, 8, 0, 0);
        columnsPanel.add(rightCol, cg);

        root.add(columnsPanel, BorderLayout.CENTER);
        return root;
    }

    /**
     * Builds the left column containing keyword search, category filter, board entries list, and action buttons.
     */
    private JPanel buildLeftBoardColumn() {
        JPanel col = new JPanel(new BorderLayout(8, 8));
        col.setBackground(PANEL_MOCHA);
        col.setBorder(createOutlinedCardBorder(12, 12, 12, 12));

        JPanel topFilter = new JPanel();
        topFilter.setLayout(new BoxLayout(topFilter, BoxLayout.Y_AXIS));
        topFilter.setBackground(PANEL_MOCHA);


        keywordSearchField = createVintageTextField("", 16);
        keywordSearchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        keywordSearchField.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { refreshFilteredBoard(); }
                @Override public void removeUpdate(DocumentEvent e) { refreshFilteredBoard(); }
                @Override public void changedUpdate(DocumentEvent e) { refreshFilteredBoard(); }
        });

        JPanel filterRow = new JPanel(new BorderLayout(6, 0));
        filterRow.setBackground(PANEL_MOCHA);

        categoryFilterCombo = new JComboBox<>(new String[]{
                "All Entries", "Notes Only", "Questions (All)", "Open Questions", "Resolved Questions", "Media & Files"
        });
        categoryFilterCombo.setBackground(CARD_LATTE);
        categoryFilterCombo.setForeground(TEXT_ESPRESSO);
        categoryFilterCombo.setBorder(new LineBorder(OUTLINE_DARK, 1, false));
        categoryFilterCombo.addActionListener(e -> refreshFilteredBoard());

        JButton clearFilterBtn = createVintageButton("Clear");
        clearFilterBtn.addActionListener(e -> {
                keywordSearchField.setText("");
                categoryFilterCombo.setSelectedIndex(0);
                refreshFilteredBoard();
        });

        filterRow.add(categoryFilterCombo, BorderLayout.CENTER);
        filterRow.add(clearFilterBtn, BorderLayout.EAST);
        topFilter.add(keywordSearchField);
        topFilter.add(Box.createVerticalStrut(6));
        topFilter.add(filterRow);

        boardJList = new JList<>(boardListModel);
        boardJList.setBackground(CARD_LATTE);
        boardJList.setForeground(TEXT_ESPRESSO);
        boardJList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        boardJList.setCellRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                    JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                    if (value instanceof StudyModels.BoardEntry entry) {
                        String tagText = "[" + entry.type.name() + "]";
                        Color rowBg = index % 2 == 0 ? CARD_LATTE : BG_CREAM_BROWN;
                        Color rowFg = TEXT_ESPRESSO;
                        String labelColorHex = "#3B2314";

                        if (entry.type == StudyModels.EntryType.NOTE) {
                            rowBg = NOTE_GLOW_BG;
                            labelColorHex = "#5C3D12";
                        } else if (entry.type == StudyModels.EntryType.QUESTION) {
                            if (entry.resolved) {
                                rowBg = QUESTION_GREEN_BG;
                                rowFg = Color.WHITE;
                                labelColorHex = "#FFFFFF";
                                tagText = "[QUESTION • RIGHT / RESOLVED]";
                            } else {
                                rowBg = QUESTION_RED_BG;
                                rowFg = Color.WHITE;
                                labelColorHex = "#FFFFFF";
                                tagText = "[QUESTION • OPEN]";
                            }
                        }

                        String summary = (entry.fileName != null && !entry.fileName.isEmpty())
                                ? entry.fileName : entry.content;
                        lbl.setText("<html><b><font color='" + labelColorHex + "'>" + tagText + "</font></b> "
                                    + escapeHtml(entry.author) + ": " + escapeHtml(summary)
                                    + (entry.responses.isEmpty() ? "" : " <i>(" + entry.responses.size() + " replies)</i>")
                                    + "</html>");
                        lbl.setBorder(new EmptyBorder(6, 8, 6, 8));

                        if (!isSelected) {
                            lbl.setBackground(rowBg);
                            lbl.setForeground(rowFg);
                        } else {
                            lbl.setBackground(BTN_BROWN);
                            lbl.setForeground(BG_CREAM_BROWN);
                        }
                    }
                    return lbl;
                }
        });

        boardJList.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        StudyModels.BoardEntry sel = boardJList.getSelectedValue();
                        if (sel != null && sel.type == StudyModels.EntryType.IMAGE) {
                            openDimmedImageLightbox(sel);
                        }
                    }
                }
        });

        JScrollPane boardScroll = new JScrollPane(boardJList);
        boardScroll.setBorder(new LineBorder(OUTLINE_DARK, 1, false));

        JPanel actionStack = new JPanel(new GridLayout(3, 1, 0, 6));
        actionStack.setBackground(PANEL_MOCHA);

        respondQuestionBtn = createVintageButton("Respond to Question");
        respondQuestionBtn.addActionListener(e -> handleRespondToQuestion());

        markResolvedBtn = createVintageButton("Mark Question Resolved");
        markResolvedBtn.addActionListener(e -> handleMarkQuestionResolved());

        saveMediaFileBtn = createVintageButton("Save Selected Media / File");
        saveMediaFileBtn.addActionListener(e -> handleSaveSelectedMediaOrFile());

        actionStack.add(respondQuestionBtn);
        actionStack.add(markResolvedBtn);
        actionStack.add(saveMediaFileBtn);

        col.add(topFilter, BorderLayout.NORTH);
        col.add(boardScroll, BorderLayout.CENTER);
        col.add(actionStack, BorderLayout.SOUTH);
        return col;
    }

    /**
     * Builds the center column with the Live Study Stream, Notes/Question tags, Doc/Img buttons, and input box.
     */
    private JPanel buildCenterStreamColumn() {
        JPanel col = new JPanel(new BorderLayout(8, 8));
        col.setBackground(CARD_LATTE);
        col.setBorder(createOutlinedCardBorder(12, 12, 12, 12));

        JPanel streamHeader = new JPanel(new BorderLayout());
        streamHeader.setBackground(CARD_LATTE);

        JLabel title = new JLabel("Live Study Stream");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setForeground(TEXT_ESPRESSO);


        streamHeader.add(title, BorderLayout.WEST);

        htmlKit = new HTMLEditorKit();
        htmlDoc = new HTMLDocument();
        chatStreamPane = new JTextPane();
        chatStreamPane.setContentType("text/html");
        chatStreamPane.setEditorKit(htmlKit);
        chatStreamPane.setDocument(htmlDoc);
        chatStreamPane.setEditable(false);
        chatStreamPane.setBackground(BG_CREAM_BROWN);
        chatStreamPane.setForeground(TEXT_ESPRESSO);

        chatStreamPane.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int pos = chatStreamPane.viewToModel2D(e.getPoint());
                    if (pos >= 0) {
                        Element elem = htmlDoc.getCharacterElement(pos);
                        Object entryIdAttr = elem.getAttributes().getAttribute("entry-id");
                        if (entryIdAttr != null) {
                            StudyModels.BoardEntry entry = entriesById.get(entryIdAttr.toString());
                            if (entry != null && entry.type == StudyModels.EntryType.IMAGE) {
                                openDimmedImageLightbox(entry);
                            }
                        }
                    }
                }
        });

        appendStreamHtml(STREAM_TIP_HTML);

        JScrollPane chatScroll = new JScrollPane(chatStreamPane);
        chatScroll.setBorder(new LineBorder(OUTLINE_DARK, 1, false));
        JPanel composerBox = new JPanel(new BorderLayout(6, 6));
        composerBox.setBackground(PANEL_MOCHA);
        composerBox.setBorder(createOutlinedCardBorder(8, 10, 8, 10));

        JPanel tagRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tagRow.setBackground(PANEL_MOCHA);

        JLabel tagLbl = new JLabel("Tag:");
        tagLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        tagLbl.setForeground(TEXT_ESPRESSO);

        tagNoteCheck = new JCheckBox("Notes");
        tagNoteCheck.setBackground(PANEL_MOCHA);
        tagNoteCheck.setForeground(TEXT_ESPRESSO);

        tagQuestionCheck = new JCheckBox("Question");
        tagQuestionCheck.setBackground(PANEL_MOCHA);
        tagQuestionCheck.setForeground(TEXT_ESPRESSO);

        tagNoteCheck.addActionListener(e -> {
                if (tagNoteCheck.isSelected()) tagQuestionCheck.setSelected(false);
        });
        tagQuestionCheck.addActionListener(e -> {
                if (tagQuestionCheck.isSelected()) tagNoteCheck.setSelected(false);
        });

        tagRow.add(tagLbl);
        tagRow.add(tagNoteCheck);
        tagRow.add(tagQuestionCheck);

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setBackground(PANEL_MOCHA);

        JPanel leftAttachPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        leftAttachPanel.setBackground(PANEL_MOCHA);

        attachDocBtn = createVintageButton("Doc");
        attachDocBtn.setToolTipText("Attach Document / File");
        attachDocBtn.addActionListener(e -> handleAttachDocument());

        attachImageBtn = createVintageButton("Img");
        attachImageBtn.setToolTipText("Attach Image");
        attachImageBtn.addActionListener(e -> handleAttachImage());

        leftAttachPanel.add(attachDocBtn);
        leftAttachPanel.add(attachImageBtn);

        messageInputField = createVintageTextField("", 24);
        messageInputField.addActionListener(e -> handleSendMessage());

        sendBtn = createVintageButton("Send");
        sendBtn.addActionListener(e -> handleSendMessage());

        inputRow.add(leftAttachPanel, BorderLayout.WEST);
        inputRow.add(messageInputField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);

        composerBox.add(tagRow, BorderLayout.NORTH);
        composerBox.add(inputRow, BorderLayout.SOUTH);

        col.add(streamHeader, BorderLayout.NORTH);
        col.add(chatScroll, BorderLayout.CENTER);
        col.add(composerBox, BorderLayout.SOUTH);
        return col;
    }

    /**
     * Builds the right column showing Connection Status (including session/joined timers), Online Peers, and Activity Log.
     */
    private JPanel buildRightStatusColumn() {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBackground(PANEL_MOCHA);
        col.setBorder(createOutlinedCardBorder(12, 12, 12, 12));

        JLabel statusHdr = new JLabel("Connection Status");
        statusHdr.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusHdr.setForeground(TEXT_ESPRESSO);
        statusHdr.setAlignmentX(Component.LEFT_ALIGNMENT);

        connectionStatusArea = new JTextArea(6, 18);
        connectionStatusArea.setEditable(false);
        connectionStatusArea.setBackground(CARD_LATTE);
        connectionStatusArea.setForeground(TEXT_ESPRESSO);
        connectionStatusArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        connectionStatusArea.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane statusScroll = new JScrollPane(connectionStatusArea);
        statusScroll.setBorder(new LineBorder(OUTLINE_DARK, 1, false));
        statusScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel peersHdr = new JLabel("Online Study Peers");
        peersHdr.setFont(new Font("SansSerif", Font.BOLD, 13));
        peersHdr.setForeground(TEXT_ESPRESSO);
        peersHdr.setAlignmentX(Component.LEFT_ALIGNMENT);

        onlinePeersList = new JList<>(onlinePeersModel);
        onlinePeersList.setBackground(CARD_LATTE);
        onlinePeersList.setForeground(TEXT_ESPRESSO);
        JScrollPane peersScroll = new JScrollPane(onlinePeersList);
        peersScroll.setBorder(new LineBorder(OUTLINE_DARK, 1, false));
        peersScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel logHdr = new JLabel("Activity Log");
        logHdr.setFont(new Font("SansSerif", Font.BOLD, 13));
        logHdr.setForeground(TEXT_ESPRESSO);
        logHdr.setAlignmentX(Component.LEFT_ALIGNMENT);

        activityLogArea = new JTextArea(8, 18);
        activityLogArea.setEditable(false);
        activityLogArea.setLineWrap(true);
        activityLogArea.setWrapStyleWord(true);
        activityLogArea.setBackground(CARD_LATTE);
        activityLogArea.setForeground(TEXT_ESPRESSO);
        activityLogArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        activityLogArea.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane logScroll = new JScrollPane(activityLogArea);
        logScroll.setBorder(new LineBorder(OUTLINE_DARK, 1, false));
        logScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        col.add(statusHdr);
        col.add(Box.createVerticalStrut(4));
        col.add(statusScroll);
        col.add(Box.createVerticalStrut(10));
        col.add(peersHdr);
        col.add(Box.createVerticalStrut(4));
        col.add(peersScroll);
        col.add(Box.createVerticalStrut(10));
        col.add(logHdr);
        col.add(Box.createVerticalStrut(4));
        col.add(logScroll);
        return col;
    }

    /**
     * Displays a dimmed overlay lightbox modal for inspecting and saving shared images.
     */
    private void openDimmedImageLightbox(StudyModels.BoardEntry entry) {
        if (entry == null || entry.base64Data == null || entry.base64Data.isEmpty()) {
            Warn.show(this, "Image Preview", "Image data is unavailable.");
            return;
        }
        byte[] imageBytes;
        try {
            imageBytes = Base64.getDecoder().decode(entry.base64Data);
        } catch (IllegalArgumentException ex) {
            Warn.show(this, "Image Preview", "Could not decode the image.", ex);
            return;
        }

        ImageIcon rawIcon = new ImageIcon(imageBytes);
        if (rawIcon.getIconWidth() <= 0 || rawIcon.getIconHeight() <= 0) {
            Warn.show(this, "Image Preview", "This image is damaged or in an unsupported format.");
            return;
        }
        int maxW = Math.max(360, getWidth() - 160);
        int maxH = Math.max(260, getHeight() - 160);
        Image displayImg = rawIcon.getImage();
        if (rawIcon.getIconWidth() > maxW || rawIcon.getIconHeight() > maxH) {
            double scale = Math.min((double) maxW / rawIcon.getIconWidth(), (double) maxH / rawIcon.getIconHeight());
            int scaledW = Math.max(1, (int) (rawIcon.getIconWidth() * scale));
            int scaledH = Math.max(1, (int) (rawIcon.getIconHeight() * scale));
            displayImg = rawIcon.getImage().getScaledInstance(scaledW, scaledH, Image.SCALE_SMOOTH);
        }

        JDialog lightbox = new JDialog(this, "Image Preview", true);
        lightbox.setUndecorated(true);
        lightbox.setBackground(new Color(0, 0, 0, 0));
        lightbox.setSize(getSize());
        lightbox.setLocationRelativeTo(this);

        JPanel dimmedOverlay = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.74f));
                g2.setColor(new Color(0x16, 0x0E, 0x09));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        dimmedOverlay.setOpaque(false);

        JPanel previewCard = new JPanel(new BorderLayout(8, 8));
        previewCard.setBackground(CARD_LATTE);
        previewCard.setBorder(createOutlinedCardBorder(12, 12, 12, 12));

        JLabel captionLbl = new JLabel(
                    (entry.fileName != null ? entry.fileName : "Shared Image") + " — shared by " + entry.author,
            SwingConstants.CENTER
        );
        captionLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        captionLbl.setForeground(TEXT_ESPRESSO);

        JLabel imgView = new JLabel(new ImageIcon(displayImg));
        imgView.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnBar.setBackground(CARD_LATTE);

        JButton downloadImgBtn = createVintageButton("Save Image");
        downloadImgBtn.addActionListener(e -> saveEntryToDisk(entry, lightbox));

        JButton closeBtn = createVintageButton("Close");
        closeBtn.addActionListener(e -> lightbox.dispose());

        btnBar.add(downloadImgBtn);
        btnBar.add(closeBtn);

        previewCard.add(captionLbl, BorderLayout.NORTH);
        previewCard.add(imgView, BorderLayout.CENTER);
        previewCard.add(btnBar, BorderLayout.SOUTH);

        dimmedOverlay.add(previewCard);
        dimmedOverlay.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    lightbox.dispose();
                }
        });

        lightbox.setContentPane(dimmedOverlay);
        lightbox.setVisible(true);
    }

    /**
     * Asks the user to confirm before saving the profile from the Save button.
     */
    private void confirmSaveProfile() {
        String typed = nicknameField.getText().trim();
        if (typed.isEmpty()) {
            Warn.show(this, "Profile", "Please enter a non-blank nickname.");
            return;
        }
        Object[] options = {"Yes", "No"};
        int choice = JOptionPane.showOptionDialog(this,
                "Save this profile?\nNickname: " + typed, "Save Profile",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                StudyModels.createAvatarIcon(currentAvatar, 56), options, options[0]);
        if (choice == 0) {
            saveHomeProfile();
        }
    }

    /**
     * Validates and saves the user's nickname from the profile sidebar.
     */
    private boolean saveHomeProfile() {
        String typed = nicknameField.getText().trim();
        if (typed.isEmpty()) {
            Warn.show(this, "Profile", "Please enter a non-blank nickname.");
            return false;
        }
        currentNick = typed;
        homeFooterStatus.setText("Saved profile: " + currentNick + " (" +
                    StudyModels.avatarDisplayLabel(currentAvatar) + ")");
        return true;
    }
    /**
     * Reads a port number from a field, warning the user and returning -1 if it is invalid.
     */
    private int readPort(JTextField field) {
        try {
            int port = Integer.parseInt(field.getText().trim());
            if (port >= 1 && port <= 65535) {
                return port;
            }
        } catch (NumberFormatException ignored) {
            // Falls through to the warning below
        }
        Warn.show(this, "Invalid Port", "Enter a port number from 1 to 65535.");
        return -1;
    }

    /**
     * Starts an embedded StudyServer on the configured port and connects the host client to it.
     */
    private void handleCreateSession() {
        if (!saveHomeProfile()) return;
        int port = readPort(defaultPortField);
        if (port < 0) return;

        cleanupSession();
        try {
            embeddedServer = new StudyServer(port,
                    message -> Warn.show(this, "Server Warning", message));
            embeddedServer.open(); // Fails here, visibly, if the port cannot be used
            embeddedServer.start();
        } catch (BindException ex) {
            cleanupSession();
            Warn.show(this, "Host Error", "Port " + port + " is already in use or not allowed. Try another port.", ex);
            return;
        } catch (IOException | RuntimeException ex) {
            cleanupSession();
            Warn.show(this, "Host Error", "Could not start the host server.", ex);
            return;
        }
        isHosting = true;
        activeHostIp = StudyModels.detectLocalIp();
        deviceIpField.setText(activeHostIp);
        activePort = port;
        connectToServer("127.0.0.1", port);
    }

    /**
     * Validates IP and port inputs and connects as a peer to an existing StudyHive session.
     */
    private void handleJoinSession() {
        if (!saveHomeProfile()) return;
        String ip = joinIpField.getText().trim();
        if (ip.isEmpty()) {
            Warn.show(this, "Invalid IP", "Enter the host's IP address.");
            return;
        }
        int port = readPort(joinPortField);
        if (port < 0) return;

        cleanupSession();
        isHosting = false;
        activeHostIp = ip;
        activePort = port;
        connectToServer(ip, port);
    }

    /**
     * Connects StudyClient, starts the session timer, updates status info, and switches to Session view.
     */
    private void connectToServer(String connectIp, int port) {
        resetSessionHistory();
        sessionElapsedSeconds = 0L;
        joinedElapsedSeconds = 0L;
        try {
            client = new StudyClient(connectIp, port, currentNick, currentAvatar, this);
            client.connect();
            sessionBannerLabel.setText("StudyHive — Session (" + activeHostIp + ":" + port + ")");
            updateConnectionStatusBox();
            sessionTimer.start();
            cardLayout.show(rootCards, CARD_SESSION);
            appendActivityLog(currentNick + (isHosting ? " (Host) created the session." : " joined the session."));
        } catch (UnknownHostException ex) {
            failConnection("Unknown host. Check the IP address.", ex);
        } catch (ConnectException ex) {
            failConnection("No session found. Check that the host is running and the IP and port are correct.", ex);
        } catch (SocketTimeoutException ex) {
            failConnection("The connection timed out. Check the network and firewall.", ex);
        } catch (IOException | RuntimeException ex) {
            failConnection("Connection failed.", ex);
        }
    }

    /**
     * Releases sockets after a failed connection and warns the user.
     */
    private void failConnection(String message, Exception ex) {
        cleanupSession();
        Warn.show(this, "Connection Error", message, ex);
    }

    /**
     * Asks the user to confirm leaving. The host is warned that the session ends for everyone.
     */
    private boolean confirmLeave(String title) {
        String message;
        if (isHosting) {
            int others = Math.max(0, onlinePeersModel.size() - 1);
            message = "You are the HOST. Leaving will END the session for everyone"
                    + (others > 0 ? " (" + others + " other peer(s) connected)" : "") + ".\n"
                    + "All chat, notes, and shared files will be cleared.\n\nEnd the session?";
        } else {
            message = "Are you sure you want to leave this session?";
        }
        Object[] options = {"Yes", "No"};
        int choice = JOptionPane.showOptionDialog(this, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]); // "No" is the safe default
        return choice == 0;
    }

    /**
     * Sends /exit if connected, stops timers/sockets, resets session state, and returns to Home view.
     */
    private void leaveSession() {
        sessionTimer.stop();
        if (client != null) {
            client.sendCommand("/exit");
        }
        cleanupSession();
        resetSessionHistory();
        sessionElapsedSeconds = 0L;
        joinedElapsedSeconds = 0L;
        cardLayout.show(rootCards, CARD_HOME);
    }

    /**
     * Clears the stream, board, peers, log, search, and composer so no old history remains.
     */
    private void resetSessionHistory() {
        allEntries.clear();
        entriesById.clear();
        boardListModel.clear();
        onlinePeersModel.clear();
        activityLogArea.setText("");

        htmlDoc = new HTMLDocument();
        chatStreamPane.setDocument(htmlDoc);
        appendStreamHtml(STREAM_TIP_HTML);

        keywordSearchField.setText("");
        categoryFilterCombo.setSelectedIndex(0);
        messageInputField.setText("");
        tagNoteCheck.setSelected(false);
        tagQuestionCheck.setSelected(false);
    }

    /**
     * Closes active client and embedded host server sockets safely.
     */
    private void cleanupSession() {
        sessionTimer.stop();
        if (client != null) {
            client.closeQuietly();
            client = null;
        }
        if (embeddedServer != null) {
            embeddedServer.stopServer();
            embeddedServer = null;
        }
    }

    /**
     * Sends a slash command, tagged note, tagged question, or regular chat message from the input box.
     */
    private void handleSendMessage() {
        String raw = messageInputField.getText().trim();
        if (raw.isEmpty()) {
            return;
        }
        if (client == null) {
            Warn.show(this, "Not Connected", "You are not connected to a session.");
            return;
        }
        messageInputField.setText("");

        if (raw.startsWith("/")) {
            if (raw.equalsIgnoreCase("/help")) {
                appendCenteredNotice("Available commands: /name <newname>, /exit, /help");
                return;
            }
            // Confirm before the server is told, so "No" keeps you connected
            if (raw.equalsIgnoreCase("/exit")) {
                if (confirmLeave("Leave Session")) leaveSession();
                return;
            }
            client.sendCommand(raw);
            return;
        }

        if (tagNoteCheck.isSelected()) {
            client.sendNote(raw);
            tagNoteCheck.setSelected(false);
        } else if (tagQuestionCheck.isSelected()) {
            client.sendQuestion(raw);
            tagQuestionCheck.setSelected(false);
        } else {
            client.sendChat(raw);
        }
    }

    /**
     * Prompts the user to pick a document/file and broadcasts it as Base64.
     */
    private void handleAttachDocument() {
        if (client == null) return;
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                String b64 = Base64.getEncoder().encodeToString(bytes);
                if (client == null) {
                    Warn.show(this, "File Error", "You are no longer connected.");
                    return;
                }
                client.sendFile(file.getName(), StudyModels.formatFileSize(bytes.length), b64);
            } catch (IOException | RuntimeException ex) {
                Warn.show(this, "File Error", "Could not read or send the file.", ex);
            } catch (OutOfMemoryError ex) {
                Warn.show(this, "File Error", "The file is too large to send. Choose a smaller one.");
            }
        }
    }

    /**
     * Prompts the user to pick an image file and broadcasts it as Base64.
     */
    private void handleAttachImage() {
        if (client == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (*.png, *.jpg, *.jpeg, *.gif)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                if (ImageIO.read(file) == null) {
                    Warn.show(this, "Image Error", "The selected file is not a supported image.");
                    return;
                }
                byte[] bytes = Files.readAllBytes(file.toPath());
                String b64 = Base64.getEncoder().encodeToString(bytes);
                if (client == null) {
                    Warn.show(this, "Image Error", "You are no longer connected.");
                    return;
                }
                client.sendImage(file.getName(), StudyModels.formatFileSize(bytes.length), b64);
            } catch (IOException | RuntimeException ex) {
                Warn.show(this, "Image Error", "Could not read or send the file.", ex);
            } catch (OutOfMemoryError ex) {
                Warn.show(this, "Image Error", "The file is too large to send. Choose a smaller one.");
            }
        }
    }

    /**
     * Prompts for a reply to the selected question and broadcasts it to the session.
     */
    private void handleRespondToQuestion() {
        StudyModels.BoardEntry selected = boardJList.getSelectedValue();
        if (selected == null || selected.type != StudyModels.EntryType.QUESTION || client == null) {
            Warn.show(this, "Respond to Question", "Select a QUESTION item from the left list first.");
            return;
        }
        String reply = JOptionPane.showInputDialog(this,
            "Reply to " + selected.author + "'s question:\n\"" + selected.content + "\"",
            "Respond to Question", JOptionPane.PLAIN_MESSAGE);
        if (reply == null) return; // Cancelled
        if (reply.trim().isEmpty()) {
            Warn.show(this, "Respond to Question", "The reply cannot be blank.");
        } else if (client == null) {
            Warn.show(this, "Respond to Question", "You are no longer connected.");
        } else {
            client.sendResponse(selected.id, reply.trim());
        }
    }

    /**
     * Toggles whether the selected question is marked right/resolved across the session.
     */
    private void handleMarkQuestionResolved() {
        StudyModels.BoardEntry selected = boardJList.getSelectedValue();
        if (selected == null || selected.type != StudyModels.EntryType.QUESTION || client == null) {
            Warn.show(this, "Mark Question Resolved", "Select a QUESTION item from the left list first.");
            return;
        }
        client.sendResolve(selected.id, !selected.resolved);
    }

    /**
     * Validates selection and saves the chosen IMAGE or FILE attachment to disk.
     */
    private void handleSaveSelectedMediaOrFile() {
        StudyModels.BoardEntry selected = boardJList.getSelectedValue();
        if (selected == null || (selected.type != StudyModels.EntryType.IMAGE && selected.type != StudyModels.EntryType.FILE)) {
            Warn.show(this, "Save Media / File", "Select an IMAGE or FILE entry in the left list to download.");
            return;
        }
        saveEntryToDisk(selected, this);
    }

    /**
     * Writes decoded Base64 entry payload to a user-chosen file path.
     */
    private void saveEntryToDisk(StudyModels.BoardEntry entry, Component parent) {
        if (entry.base64Data == null || entry.base64Data.isEmpty()) {
            Warn.show(parent, "Download Error", "No file payload available for this entry.");
            return;
        }
        JFileChooser saver = new JFileChooser();
        saver.setSelectedFile(new File(entry.fileName != null ? entry.fileName : "studyhive_attachment"));
        if (saver.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            try {
                byte[] decoded = Base64.getDecoder().decode(entry.base64Data);
                Files.write(saver.getSelectedFile().toPath(), decoded);
                appendActivityLog("Saved attachment: " + saver.getSelectedFile().getName());
                JOptionPane.showMessageDialog(parent, "Saved to " + saver.getSelectedFile().getAbsolutePath(),
                    "Download Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException | RuntimeException ex) {
                Warn.show(parent, "Save Error", "Failed to save the file.", ex);
            } catch (OutOfMemoryError ex) {
                Warn.show(parent, "Save Error", "The file is too large to save.");
            }
        }
    }

    /**
     * Rebuilds the left board list based on the current keyword query and category filter.
     */
    private void refreshFilteredBoard() {
        String kw = keywordSearchField.getText().trim().toLowerCase();
        String filter = (String) categoryFilterCombo.getSelectedItem();

        boardListModel.clear();
        for (StudyModels.BoardEntry e : allEntries) {
            if ("Notes Only".equals(filter) && e.type != StudyModels.EntryType.NOTE) continue;
            if ("Questions (All)".equals(filter) && e.type != StudyModels.EntryType.QUESTION) continue;
            if ("Open Questions".equals(filter) && (e.type != StudyModels.EntryType.QUESTION || e.resolved)) continue;
            if ("Resolved Questions".equals(filter) && (e.type != StudyModels.EntryType.QUESTION || !e.resolved)) continue;
            if ("Media & Files".equals(filter)
                        && e.type != StudyModels.EntryType.IMAGE && e.type != StudyModels.EntryType.FILE) continue;

            if (!kw.isEmpty()) {
                boolean matchText = (e.content != null && e.content.toLowerCase().contains(kw))
                        || (e.fileName != null && e.fileName.toLowerCase().contains(kw))
                        || (e.author != null && e.author.toLowerCase().contains(kw));
                if (!matchText) continue;
            }
            boardListModel.addElement(e);
        }
    }

    /**
     * Updates the right-side connection status text, showing Session Time for everyone
     * and Joined Time additionally for joining peers.
     */
    private void updateConnectionStatusBox() {
        StringBuilder sb = new StringBuilder();
        sb.append("Role: ").append(isHosting ? "Host" : "Peer").append("\n");
        sb.append("Server: ").append(activeHostIp).append("\n");
        sb.append("Port: ").append(activePort).append("\n");
        sb.append("User: ").append(currentNick).append("\n");
        sb.append("Peers Connected: ").append(Math.max(1, onlinePeersModel.size())).append(" ");
        sb.append("Session Time: ").append(StudyModels.formatDuration(sessionElapsedSeconds));
        if (!isHosting) {
            sb.append("\nJoined Time: ").append(StudyModels.formatDuration(joinedElapsedSeconds));
        }
        connectionStatusArea.setText(sb.toString());
    }

    private final Map<String, String> avatarImageUrls = new HashMap<>();

    /**
     * Returns an image tag for a sender's avatar. The stream can only load images
     * from a URL, so each avatar is saved once as a temporary PNG.
     */
    private String avatarImageHtml(String avatar) {
        String url = avatarImageUrls.get(avatar);
        if (url == null) {
            try {
                File file = File.createTempFile("studyhive-avatar", ".png");
                file.deleteOnExit();
                BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = image.createGraphics();
                StudyModels.createAvatarIcon(avatar, 28).paintIcon(null, g2, 0, 0);
                g2.dispose();
                ImageIO.write(image, "png", file);
                url = file.toURI().toString();
                avatarImageUrls.put(avatar, url);
            } catch (IOException | RuntimeException ex) {
                Warn.once("streamAvatar", "Avatar Warning", "Could not show an avatar in the chat.", ex);
                return "";
            }
        }
        return "<img src='" + url + "' width='28' height='28'>";
    }

    /**
     * Inserts HTML markup at the end of the live stream and auto-scrolls to the bottom.
     */
    private void appendStreamHtml(String html) {
        try {
            htmlKit.insertHTML(htmlDoc, htmlDoc.getLength(), html, 0, 0, null);
            chatStreamPane.setCaretPosition(htmlDoc.getLength());
        } catch (BadLocationException | IOException | RuntimeException ex) {
            Warn.show(this, "Display Error", "Could not show an item in the study stream.", ex);
        }
    }
    /**
     * Appends a center-aligned notice (such as join/leave or note/question posted) to the stream.
     */
    private void appendCenteredNotice(String text) {
        appendStreamHtml("<div style='font-family:SansSerif;color:#684F3E;font-size:12px;"
                    + "text-align:center;margin:6px 0;'><i>[" + StudyModels.nowTime() + "] "
                    + escapeHtml(text) + "</i></div>");
    }

    /**
     * Appends a timestamped event line to the right-side activity log.
     */
    private void appendActivityLog(String text) {
        activityLogArea.append("[" + StudyModels.nowTime() + "] " + text + "\n");
        activityLogArea.setCaretPosition(activityLogArea.getDocument().getLength());
    }

    /**
     * Escapes HTML special characters before inserting dynamic text into the stream.
     */
    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // =========================================================================
    // HiveListener Callbacks
    // =========================================================================

    @Override
    public void onSessionSynced(long initialSessionElapsedSeconds) {
        SwingUtilities.invokeLater(() -> {
                this.sessionElapsedSeconds = Math.max(0L, initialSessionElapsedSeconds);
                this.joinedElapsedSeconds = 0L;
                updateConnectionStatusBox();
        });
    }

    @Override
    public void onChatMessage(String sender, String avatar, String message, String timestamp) {
        SwingUtilities.invokeLater(() -> {
                appendStreamHtml("<div style='font-family:SansSerif;color:#2B1A10;margin:5px 0;'>"
                            + avatarImageHtml(avatar) + "&nbsp;<b>" + escapeHtml(sender) + "</b> "
                            + "<span style='color:#684F3E;font-size:11px;'>" + escapeHtml(timestamp) + "</span><br/>"
                            + escapeHtml(message) + "</div>");
                appendActivityLog("Message from " + sender);
        });
    }

    @Override
    public void onBoardEntryAdded(StudyModels.BoardEntry entry) {
        SwingUtilities.invokeLater(() -> {
                allEntries.add(entry);
                entriesById.put(entry.id, entry);
                refreshFilteredBoard();

                if (entry.type == StudyModels.EntryType.NOTE) {
                    // Subtle warm glow highlight for notes (not overly bright)
                    appendStreamHtml("<div style='font-family:SansSerif;background-color:#F6E2B3;"
                                + "border:1px solid #8C6239;color:#2B1A10;padding:6px 10px;margin:6px 0;'>"
                                + "<b>[NOTE] " + escapeHtml(entry.author) + ":</b> "
                                + escapeHtml(entry.content) + "</div>");
                } else if (entry.type == StudyModels.EntryType.QUESTION) {
                    // Solid red for open questions; turns green once responded and marked right
                    String bgHex = entry.resolved ? "#3E8E55" : "#D94336";
                    String statusTag = entry.resolved ? "QUESTION • RIGHT / RESOLVED" : "QUESTION • OPEN";
                    appendStreamHtml("<div style='font-family:SansSerif;background-color:" + bgHex + ";"
                                + "border:1px solid #3B2314;color:#FFFFFF;padding:6px 10px;margin:6px 0;'>"
                                + "<b>[" + statusTag + "] " + escapeHtml(entry.author) + ":</b> "
                                + escapeHtml(entry.content) + "</div>");
                } else if (entry.type == StudyModels.EntryType.IMAGE) {
                    appendStreamHtml("<div style='font-family:SansSerif;color:#2B1A10;margin:6px 0;'>"
                                + "<b>" + escapeHtml(entry.author) + "</b> shared an image: "
                                + "<span entry-id='" + escapeHtml(entry.id) + "' style='color:#8C6239;text-decoration:underline;cursor:pointer;'>"
                                + "[Click to Preview: " + escapeHtml(entry.fileName) + "]</span></div>");
                } else if (entry.type == StudyModels.EntryType.FILE) {
                    appendStreamHtml("<div style='font-family:SansSerif;color:#2B1A10;margin:6px 0;'>"
                                + "<b>" + escapeHtml(entry.author) + "</b> shared file: <u>"
                                + escapeHtml(entry.fileName) + "</u> (" + escapeHtml(entry.content) + ") "
                                + "<i>— select in left panel to save</i></div>");
                }
                appendActivityLog("Added " + entry.type + " by " + entry.author);
        });
    }

    @Override
    public void onBoardResponseAdded(String entryId, StudyModels.ResponseItem response) {
        SwingUtilities.invokeLater(() -> {
                StudyModels.BoardEntry entry = entriesById.get(entryId);
                if (entry != null) {
                    entry.responses.add(response);
                    refreshFilteredBoard();
                    appendStreamHtml("<div style='font-family:SansSerif;color:#2B1A10;margin:4px 0 4px 16px;'>"
                                + "↳ <b>" + escapeHtml(response.author) + "</b> replied: "
                                + escapeHtml(response.text) + "</div>");
                    appendActivityLog(response.author + " replied to a question");
                }
        });
    }

    @Override
    public void onBoardEntryResolved(String entryId, boolean resolved) {
        SwingUtilities.invokeLater(() -> {
                StudyModels.BoardEntry entry = entriesById.get(entryId);
                if (entry != null) {
                    entry.resolved = resolved;
                    refreshFilteredBoard();
                    appendCenteredNotice("Question marked " + (resolved ? "RIGHT / RESOLVED (Green)" : "OPEN (Red)"));
                    appendActivityLog("Question status changed to " + (resolved ? "RESOLVED" : "OPEN"));
                }
        });
    }

    @Override
    public void onOnlinePeersUpdated(List<String> peers) {
        SwingUtilities.invokeLater(() -> {
                onlinePeersModel.clear();
                for (String p : peers) {
                    onlinePeersModel.addElement("• " + p);
                }
                updateConnectionStatusBox();
        });
    }

    @Override
    public void onSystemNotice(String category, String notice) {
        SwingUtilities.invokeLater(() -> {
                appendCenteredNotice(notice);
                appendActivityLog(notice);
                if ("INFO".equals(category) && (notice.contains("already taken")
                        || notice.contains("cannot be blank") || notice.startsWith("Unknown command"))) {
                    Warn.show(this, "Command Warning", notice);
                } else if ("ERROR".equals(category)) {
                    Warn.show(this, "Server Warning", notice);
                }
        });
    }

    @Override
    public void onSystemWarning(String message) {
        Warn.show(this, "Connection Warning", message);
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
                if (client == null) return; // The user already left
                sessionTimer.stop();
                appendCenteredNotice("Disconnected: " + reason);
                appendActivityLog("Disconnected: " + reason);
                Warn.show(this, "Disconnected", reason);
        });
    }

    /**
     * Entry point for StudyHive.
     * Applies the warm cream-brown and coffee-brown vintage UI theme and opens the main window.
     */
    static class Main {

        /**
         * Configures Swing UI defaults and launches StudyHiveUI on the Event Dispatch Thread.
         */
        public static void main(String[] args) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                Warn.show(null, "Theme Warning", "Could not apply the system look and feel.", ex);
            }

            // Safety net: any exception not handled elsewhere still produces a warning
            Thread.setDefaultUncaughtExceptionHandler((thread, ex) ->
                    Warn.show(null, "Unexpected Error", "Something went wrong.", ex));

            // [MODIFIABLE THEME PALETTE] Adjust hex RGB values below to customize the vintage palette.
            // REMINDER: Keep sufficient contrast between backgrounds and text/icons so labels stay legible.
            Color creamBrownBg = new Color(0xEC, 0xE0, 0xD1);   // Warm cream-brown background
            Color vintageBtnBrown = new Color(0x8C, 0x62, 0x39); // Medium coffee-brown button fill
            Color darkOutline = new Color(0x3B, 0x23, 0x14);    // Dark espresso border outline

            UIManager.put("Panel.background", creamBrownBg);
            UIManager.put("Button.background", vintageBtnBrown);
            UIManager.put("Button.foreground", creamBrownBg);
            UIManager.put("TextField.border", BorderFactory.createLineBorder(darkOutline, 1));
            UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 13));

            SwingUtilities.invokeLater(() -> {
                try {
                    StudyHiveUI frame = new StudyHiveUI();
                    frame.setVisible(true);
                } catch (RuntimeException ex) {
                    Warn.show(null, "Startup Error", "StudyHive could not start.", ex);
                }
            });
        }
    }

    /**
     * Shared domain models, formatting/network utilities, Base64 protocol helpers,
     * and circular avatar/logo rendering for StudyHive.
     */
    static class StudyModels {

        // [MODIFIABLE DEFAULT PORT] Change default port if another local app uses 5000.
        public static final int DEFAULT_PORT = 5000;

        // [MODIFIABLE ANIMAL AVATARS] Animal-only preset list used in the profile avatar picker.
        // REMINDER: If you add/rename an animal here and place image files in src/main/resources/avatars/,
        // ensure the image files are placed inside the project resources folder and match the lowercase name
        // (e.g., "BEAR" -> src/main/resources/avatars/bear.png or .jpg).
        public static final String[] ANIMAL_AVATARS = {"OWL", "FOX", "CAT", "BEAR", "RABBIT", "DEER"};

        /**
         * Types of structured study board items broadcast across the session.
         */
        public enum EntryType {
            NOTE, QUESTION, IMAGE, FILE
        }

        /**
         * Represents a single peer reply attached to a study question.
         */
        public static class ResponseItem {
            public final String author;
            public final String text;
            public final String timestamp;

            /**
             * Creates an immutable question response record.
             */
            public ResponseItem(String author, String text, String timestamp) {
                this.author = author;
                this.text = text;
                this.timestamp = timestamp;
            }
        }

        /**
         * Represents a note, question, image, or file shared on the study board.
         */
        public static class BoardEntry {
            public final String id;
            public final EntryType type;
            public final String author;
            public final String content;
            public final String fileName;
            public final String base64Data;
            public final String timestamp;
            public boolean resolved;
            public final List<ResponseItem> responses = new ArrayList<>();

            /**
             * Creates a board entry with optional file/image payload and resolution state.
             */
            public BoardEntry(String id, EntryType type, String author, String content,
                String fileName, String base64Data, String timestamp, boolean resolved) {
                this.id = id;
                this.type = type;
                this.author = author;
                this.content = content;
                this.fileName = fileName;
                this.base64Data = base64Data;
                this.timestamp = timestamp;
                this.resolved = resolved;
            }
        }

        /**
         * Returns the current local wall-clock time formatted as HH:mm.
         */
        public static String nowTime() {
            return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        }

        /**
         * Formats a non-negative elapsed second count into HH:MM:SS for session timers.
         */
        public static String formatDuration(long totalSeconds) {
            long safe = Math.max(0L, totalSeconds);
            long hours = safe / 3600L;
            long minutes = (safe % 3600L) / 60L;
            long seconds = safe % 60L;
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        }

        /**
         * Converts raw byte counts into readable B, KB, or MB labels.
         */
        public static String formatFileSize(long bytes) {
            if (bytes < 1024) return bytes + " B";
            if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        }

        public static final String NO_NETWORK = "Not connected";

        /**
         * Returns this device's LAN IPv4 address, never a 127.x loopback address.
         */
        public static String detectLocalIp() {
            // Ask the OS which adapter it uses to reach the network (UDP connect sends no data)
            try (java.net.DatagramSocket probe = new java.net.DatagramSocket()) {
                probe.connect(InetAddress.getByName("8.8.8.8"), 53);
                InetAddress addr = probe.getLocalAddress();
                if (isUsable(addr)) {
                    return addr.getHostAddress();
                }
            } catch (Exception ignored) {
                // No internet route (for example a LAN-only hotspot): check the adapters below
            }
            try {
                String fallback = null;
                Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
                while (ifaces.hasMoreElements()) {
                    NetworkInterface iface = ifaces.nextElement();
                    if (!iface.isUp() || iface.isLoopback()) continue;
                    String name = iface.getDisplayName().toLowerCase();
                    boolean virtual = iface.isVirtual() || name.contains("virtual")
                            || name.contains("vmware") || name.contains("hyper-v") || name.contains("docker");
                    Enumeration<InetAddress> addrs = iface.getInetAddresses();
                    while (addrs.hasMoreElements()) {
                        InetAddress addr = addrs.nextElement();
                        if (!isUsable(addr)) continue;
                        if (!virtual) return addr.getHostAddress();
                        if (fallback == null) fallback = addr.getHostAddress();
                    }
                }
                if (fallback != null) return fallback;
            } catch (Exception e) {
                Warn.once("ip", "Network Warning", "Could not detect your IP address.", e);
            }
            return NO_NETWORK;
        }

        /** True for a real IPv4 address (not loopback, empty, or self-assigned 169.254.x.x). */
        private static boolean isUsable(InetAddress addr) {
            return addr instanceof Inet4Address && !addr.isLoopbackAddress()
                    && !addr.isAnyLocalAddress() && !addr.isLinkLocalAddress();
        }

        /**
         * Builds a circular avatar icon from a custom uploaded image ("CUSTOM:<base64>"),
         * a bundled animal image resource, or a warm vintage animal fallback badge.
         */
        public static ImageIcon createAvatarIcon(String avatarSpec, int size) {
            BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = canvas.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            BufferedImage sourceImg = loadAvatarSourceImage(avatarSpec);

            Ellipse2D.Float circle = new Ellipse2D.Float(1, 1, size - 2, size - 2);
            g2.setClip(circle);

            if (sourceImg != null) {
                int w = sourceImg.getWidth();
                int h = sourceImg.getHeight();
                int crop = Math.min(w, h);
                int x = (w - crop) / 2;
                int y = (h - crop) / 2;
                BufferedImage cropped = sourceImg.getSubimage(x, y, crop, crop);
                Image scaled = cropped.getScaledInstance(size, size, Image.SCALE_SMOOTH);
                g2.drawImage(scaled, 0, 0, null);
            } else {
                // [MODIFIABLE FALLBACK ANIMAL BADGE COLORS] Adjust colors if no image file is found.
                String key = (avatarSpec == null || avatarSpec.isBlank()) ? "CAT" : avatarSpec.toUpperCase();
                Color bg = switch (key) {
                    case "OWL" -> new Color(0xA9, 0xC4, 0xC0);
                    case "FOX" -> new Color(0xF2, 0xD7, 0xA6);
                    case "BEAR" -> new Color(0xC8, 0xD5, 0xA8);
                    case "RABBIT" -> new Color(0xE8, 0xBF, 0xB8);
                    case "DEER" -> new Color(0xB7, 0xD0, 0xA0);
                    default -> new Color(0xC9, 0xC3, 0xE0);
                };
                g2.setColor(bg);
                g2.fill(circle);

                if (drawAnimal(g2, key, size)) {
                    // Animal picture drawn; skip the text badge
                } else {
                g2.setColor(new Color(0xEC, 0xE0, 0xD1));
                int fontSize = Math.max(9, size / 4);
                g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
                FontMetrics fm = g2.getFontMetrics();
                String label = key.length() > 5 ? key.substring(0, 5) : key;
                int tx = (size - fm.stringWidth(label)) / 2;
                int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(label, tx, ty);
                }
            }

            g2.setClip(null);
            g2.setColor(new Color(0x3B, 0x23, 0x14));
            g2.setStroke(new BasicStroke(Math.max(1.5f, size / 32f)));
            g2.draw(circle);
            g2.dispose();
            return new ImageIcon(canvas);
        }

        /**
         * Draws a cartoon animal face on a 100x100 grid scaled to the icon size.
         * Returns false for an unknown animal name.
         */
        private static boolean drawAnimal(Graphics2D target, String key, int size) {
            if (!java.util.Arrays.asList(ANIMAL_AVATARS).contains(key)) return false;
            Graphics2D g = (Graphics2D) target.create();
            g.scale(size / 100.0, size / 100.0);

            Color dark = new Color(0x2B, 0x1A, 0x10);
            Color white = new Color(0xFF, 0xFA, 0xF2);
            Color pink = new Color(0xE8, 0x9A, 0x9A);

            switch (key) {
                case "OWL" -> {
                    Color body = new Color(0x7B, 0x53, 0x34);
                    triangle(g, body, 18, 14, 45, 28, 20, 48);
                    triangle(g, body, 82, 14, 55, 28, 80, 48);
                    oval(g, body, 16, 22, 68, 70);
                    oval(g, new Color(0xD8, 0xB8, 0x8C), 30, 58, 40, 34);
                    oval(g, white, 21, 31, 29, 29);
                    oval(g, white, 50, 31, 29, 29);
                    eye(g, 35.5, 45.5, 8);
                    eye(g, 64.5, 45.5, 8);
                    triangle(g, new Color(0xE9, 0x9B, 0x2D), 43, 55, 57, 55, 50, 68);
                }
                case "FOX" -> {
                    Color fur = new Color(0xD9, 0x6C, 0x2C);
                    triangle(g, fur, 14, 10, 45, 34, 18, 52);
                    triangle(g, fur, 86, 10, 55, 34, 82, 52);
                    triangle(g, dark, 20, 19, 35, 33, 23, 39);
                    triangle(g, dark, 80, 19, 65, 33, 77, 39);
                    oval(g, fur, 18, 26, 64, 52);
                    triangle(g, fur, 18, 52, 82, 52, 50, 90);
                    triangle(g, white, 19, 55, 48, 66, 48, 88);
                    triangle(g, white, 81, 55, 52, 66, 52, 88);
                    eye(g, 36, 50, 5);
                    eye(g, 64, 50, 5);
                    oval(g, dark, 43, 76, 14, 11);
                }
                case "CAT" -> {
                    Color fur = new Color(0x8D, 0x8A, 0x93);
                    triangle(g, fur, 17, 12, 46, 32, 18, 52);
                    triangle(g, fur, 83, 12, 54, 32, 82, 52);
                    triangle(g, pink, 22, 22, 37, 32, 23, 42);
                    triangle(g, pink, 78, 22, 63, 32, 77, 42);
                    oval(g, fur, 16, 26, 68, 62);
                    oval(g, white, 33, 60, 34, 24);
                    eye(g, 36, 50, 6);
                    eye(g, 64, 50, 6);
                    triangle(g, pink, 45, 63, 55, 63, 50, 69);
                    g.setColor(dark);
                    g.setStroke(new BasicStroke(1.6f));
                    g.drawLine(50, 69, 45, 75);
                    g.drawLine(50, 69, 55, 75);
                    for (int dy = -5; dy <= 5; dy += 5) {
                        g.drawLine(30, 68 + dy / 2, 10, 68 + dy);
                        g.drawLine(70, 68 + dy / 2, 90, 68 + dy);
                    }
                }
                case "BEAR" -> {
                    Color fur = new Color(0x8A, 0x5A, 0x34);
                    Color tan = new Color(0xD9, 0xB3, 0x84);
                    oval(g, fur, 12, 16, 30, 30);
                    oval(g, fur, 58, 16, 30, 30);
                    oval(g, tan, 19, 23, 16, 16);
                    oval(g, tan, 65, 23, 16, 16);
                    oval(g, fur, 16, 24, 68, 66);
                    oval(g, tan, 31, 55, 38, 30);
                    eye(g, 36, 48, 5);
                    eye(g, 64, 48, 5);
                    oval(g, dark, 42, 60, 16, 11);
                    g.setColor(dark);
                    g.setStroke(new BasicStroke(2f));
                    g.drawLine(50, 70, 50, 76);
                    g.drawArc(42, 69, 16, 10, 200, 140);
                }
                case "RABBIT" -> {
                    oval(g, white, 27, 4, 19, 52);
                    oval(g, white, 54, 4, 19, 52);
                    oval(g, pink, 32, 11, 9, 36);
                    oval(g, pink, 59, 11, 9, 36);
                    oval(g, white, 20, 36, 60, 55);
                    eye(g, 38, 57, 5);
                    eye(g, 62, 57, 5);
                    triangle(g, pink, 45, 68, 55, 68, 50, 74);
                    g.setColor(dark);
                    g.setStroke(new BasicStroke(1.6f));
                    g.drawLine(50, 74, 45, 79);
                    g.drawLine(50, 74, 55, 79);
                    g.fillRect(46, 80, 8, 7);
                    g.setColor(white);
                    g.fillRect(47, 80, 6, 6);
                }
                case "DEER" -> {
                    Color fur = new Color(0xB5, 0x78, 0x45);
                    g.setColor(new Color(0x5C, 0x3A, 0x20));
                    g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawPolyline(new int[]{39, 32, 28}, new int[]{36, 22, 6}, 3);
                    g.drawLine(32, 22, 18, 16);
                    g.drawPolyline(new int[]{61, 68, 72}, new int[]{36, 22, 6}, 3);
                    g.drawLine(68, 22, 82, 16);
                    oval(g, fur, 8, 36, 32, 18);
                    oval(g, fur, 60, 36, 32, 18);
                    oval(g, pink, 14, 41, 18, 8);
                    oval(g, pink, 68, 41, 18, 8);
                    oval(g, fur, 26, 28, 48, 64);
                    oval(g, new Color(0xF1, 0xDF, 0xC2), 34, 64, 32, 27);
                    eye(g, 38, 52, 5);
                    eye(g, 62, 52, 5);
                    oval(g, dark, 42, 70, 16, 11);
                }
                default -> {
                }
            }
            g.dispose();
            return true;
        }

        private static void oval(Graphics2D g, Color color, int x, int y, int w, int h) {
            g.setColor(color);
            g.fillOval(x, y, w, h);
        }

        private static void triangle(Graphics2D g, Color color, int x1, int y1, int x2, int y2, int x3, int y3) {
            g.setColor(color);
            g.fillPolygon(new int[]{x1, x2, x3}, new int[]{y1, y2, y3}, 3);
        }

        /** A dark round eye with a small highlight. */
        private static void eye(Graphics2D g, double cx, double cy, double r) {
            g.setColor(new Color(0x2B, 0x1A, 0x10));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(cx - r * 0.1, cy - r * 0.65, r * 0.6, r * 0.6));
        }

        /**
         * Loads a custom Base64 avatar image or looks up a matching animal image in /avatars/.
         */
        private static BufferedImage loadAvatarSourceImage(String avatarSpec) {
            if (avatarSpec == null || avatarSpec.isBlank()) return null;
            try {
                if (avatarSpec.startsWith("CUSTOM:")) {
                    byte[] bytes = Base64.getDecoder().decode(avatarSpec.substring("CUSTOM:".length()));
                    return ImageIO.read(new ByteArrayInputStream(bytes));
                }
                // [MODIFIABLE AVATAR RESOURCE PATH] Change "/avatars/" if you store animal images elsewhere.
                // REMINDER: Ensure image files (e.g., owl.png, fox.png, cat.png, bear.png, rabbit.png, deer.png)
                // are placed inside the project resources folder (such as src/main/resources/avatars/) so Maven/NetBeans
                // copies them into the compiled classpath.
                String lower = avatarSpec.toLowerCase();
                for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
                    InputStream stream = StudyModels.class.getResourceAsStream("/avatars/" + lower + ext);
                    if (stream != null) {
                        return ImageIO.read(stream);
                    }
                }
            } catch (Exception ex) {
                Warn.once("avatar", "Avatar Warning", "An avatar picture could not be loaded.", ex);
            }
            return null;
        }

        /**
         * Builds the StudyHive brand logo icon from a custom logo image resource,
         * falling back to a clean vintage StudyHive emblem if no image file is bundled.
         */
        public static ImageIcon createStudyHiveLogoIcon(int width, int height) {
            BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = canvas.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            try {
                // [MODIFIABLE LOGO RESOURCE PATH] Replace with your own StudyHive logo file in resources.
                // REMINDER: Ensure your logo image file (e.g., src/main/resources/logo/studyhive_logo.png)
                // is included inside the project folder and packaged in the build output.
                for (String path : new String[]{"/logo/studyhive_logo.png", "/logo/studyhive_logo.jpg", "/studyhive_logo.png"}) {
                    InputStream stream = StudyModels.class.getResourceAsStream(path);
                    if (stream != null) {
                        BufferedImage logoImg = ImageIO.read(stream);
                        if (logoImg != null) {
                            double scale = Math.min((double) width / logoImg.getWidth(), (double) height /logoImg.getHeight());
                            int drawW = Math.max(1, (int) (logoImg.getWidth() * scale));
                            int drawH = Math.max(1, (int) (logoImg.getHeight() * scale));
                            int dx = (width - drawW) / 2;
                            int dy = (height - drawH) / 2;
                            g2.drawImage(logoImg.getScaledInstance(drawW, drawH, Image.SCALE_SMOOTH), dx, dy, null);
                            g2.dispose();
                            return new ImageIcon(canvas);
                        }
                    }
                }
            } catch (Exception ex) {
                Warn.once("logo", "Logo Warning", "The logo picture could not be loaded.", ex);
            }

            // Fallback vintage emblem (rounded coffee badge + open book motif)
            int pad = 2;
            g2.setColor(new Color(0x8C, 0x62, 0x39));
            g2.fillRoundRect(pad, pad, width - pad * 2, height - pad * 2, 10, 10);
            g2.setColor(new Color(0x3B, 0x23, 0x14));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(pad, pad, width - pad * 2, height - pad * 2, 10, 10);

            g2.setColor(new Color(0xF5, 0xEE, 0xE4));
            int bookW = Math.max(12, width - 14);
            int bookH = Math.max(10, height - 16);
            int bx = (width - bookW) / 2;
            int by = (height - bookH) / 2;
            g2.fillRoundRect(bx, by, bookW, bookH, 4, 4);
            g2.setColor(new Color(0x3B, 0x23, 0x14));
            g2.drawLine(width / 2, by, width / 2, by + bookH);

            g2.dispose();
            return new ImageIcon(canvas);
        }

        /**
         * Returns a short readable label for an avatar specification.
         */
        public static String avatarDisplayLabel(String avatarSpec) {
            if (avatarSpec == null || avatarSpec.isBlank()) return "CAT";
            if (avatarSpec.startsWith("CUSTOM:")) return "PHOTO";
            return avatarSpec.toUpperCase();
        }

        /**
         * Encodes text fields in UTF-8 Base64 so single-line pipe-delimited frames never break.
         */
        public static String encodeField(String raw) {
            if (raw == null) return "";
            return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        }

        /**
         * Decodes a UTF-8 Base64 protocol field back into plain text.
         */
        public static String decodeField(String encoded) {
            if (encoded == null || encoded.isEmpty()) return "";
            return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        }
    }

    /**
     * Multi-client TCP server for a hosted StudyHive session.
     * Tracks room start time, active peers, board history, replies, and question resolution state.
     */
    static class StudyServer extends Thread {

        private final int port;
        private final long sessionStartEpochSec;
        private ServerSocket serverSocket;
        private volatile boolean running = false;
        private final java.util.function.Consumer<String> warningHandler;

        private final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());
        private final Map<String, StudyModels.BoardEntry> boardHistory =
                Collections.synchronizedMap(new LinkedHashMap<>());

        /**
         * Constructs a StudyServer on the specified TCP port and records session start time.
         */
        public StudyServer(int port, java.util.function.Consumer<String> warningHandler) {
            super("StudyHive-Server-" + port);
            this.port = port;
            this.warningHandler = warningHandler;
            this.sessionStartEpochSec = System.currentTimeMillis() / 1000L;
            setDaemon(true);
        }

        /**
         * Returns elapsed session duration in seconds since the host created the room.
         */
        public long getElapsedSessionSeconds() {
            return Math.max(0L, (System.currentTimeMillis() / 1000L) - sessionStartEpochSec);
        }

        /**
         * Binds the port before the thread starts so the caller can report a failure.
         */
        public void open() throws IOException {
            serverSocket = new ServerSocket(port);
            running = true;
        }

        /**
         * Accepts incoming peer connections until stopped.
         */
        @Override
        public void run() {
            try {
                while (running) {
                    Socket socket = serverSocket.accept();
                    ClientHandler handler = new ClientHandler(socket);
                    handler.start();
                }
            } catch (IOException ex) {
                if (running) { // Not caused by stopServer()
                    warningHandler.accept("The server stopped accepting connections: " + ex.getMessage());
                }
            }
        }

        /**
         * Stops accepting connections, closes active client sockets, and releases the server port.
         */
        public void stopServer() {
            running = false;
            synchronized (clients) {
                for (ClientHandler ch : new ArrayList<>(clients)) {
                    ch.closeQuietly();
                }
                clients.clear();
            }
            try {
                if (serverSocket != null && !serverSocket.isClosed()) {
                    serverSocket.close();
                }
            } catch (IOException ex) {
                warningHandler.accept("Could not close the server port: " + ex.getMessage());
            }
        }

        /**
         * Checks case-insensitively whether a nickname is already registered in the session.
         */
        private boolean isNicknameTaken(String nick) {
            synchronized (clients) {
                for (ClientHandler ch : clients) {
                    if (ch.nickname != null && ch.nickname.equalsIgnoreCase(nick)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /**
         * Sends a protocol line to every currently connected client.
         */
        private void broadcast(String frame) {
            synchronized (clients) {
                for (ClientHandler ch : new ArrayList<>(clients)) {
                    ch.sendLine(frame);
                }
            }
        }

        /**
         * Broadcasts the updated list of connected peer nicknames to all clients.
         */
        private void broadcastPeerList() {
            List<String> names = new ArrayList<>();
            synchronized (clients) {
                for (ClientHandler ch : clients) {
                    if (ch.nickname != null) {
                        names.add(StudyModels.encodeField(ch.nickname));
                    }
                }
            }
            broadcast("PEERS|" + String.join(",", names));
        }

        /**
         * Handles a single connected peer's handshake, incoming frames, and disconnect cleanup.
         */
        private class ClientHandler extends Thread {
            private final Socket socket;
            private BufferedReader in;
            private PrintWriter out;
            private String nickname;
            private String avatar = "CAT";

            /**
             * Creates a daemon handler thread for a connected peer socket.
             */
            ClientHandler(Socket socket) {
                super("StudyHive-ClientHandler");
                this.socket = socket;
                setDaemon(true);
            }

            /**
             * Thread-safely writes a single protocol frame line to this client.
             */
            synchronized void sendLine(String line) {
                if (out != null) {
                    out.println(line);
                    out.flush();
                }
            }

            /**
             * Closes the client socket without throwing.
             */
            void closeQuietly() {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }

            /**
             * Processes the JOIN handshake, syncs session history, and loops over client messages.
             */
            @Override
            public void run() {
                try {
                    in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                    String joinLine = in.readLine();
                    if (joinLine == null || !joinLine.startsWith("JOIN|")) {
                        closeQuietly();
                        return;
                    }

                    String[] jp = joinLine.split("\\|", -1);
                    String requestedNick = jp.length > 1 ? StudyModels.decodeField(jp[1]).trim() : "";
                    String requestedAvatar = jp.length > 2 ? StudyModels.decodeField(jp[2]).trim() : "CAT";

                    if (requestedNick.isEmpty()) {
                        sendLine("ERROR|" + StudyModels.encodeField("Nickname cannot be blank."));
                        closeQuietly();
                        return;
                    }

                    synchronized (clients) {
                        if (isNicknameTaken(requestedNick)) {
                            sendLine("ERROR|" + StudyModels.encodeField("Nickname '" + requestedNick + "' is already in use."));
                            closeQuietly();
                            return;
                        }
                        this.nickname = requestedNick;
                        this.avatar = requestedAvatar.isEmpty() ? "CAT" : requestedAvatar;
                        clients.add(this);
                    }

                    // WELCOME|<nick>|<elapsedSessionSeconds>
                    sendLine("WELCOME|" + StudyModels.encodeField(this.nickname) + "|" + getElapsedSessionSeconds());

                    synchronized (boardHistory) {
                        for (StudyModels.BoardEntry entry : boardHistory.values()) {
                            sendLine(formatEntryFrame(entry));
                            for (StudyModels.ResponseItem resp : entry.responses) {
                                sendLine("REPLY|" + entry.id + "|"
                                            + StudyModels.encodeField(resp.author) + "|"
                                            + StudyModels.encodeField(resp.text) + "|"
                                            + StudyModels.encodeField(resp.timestamp));
                            }
                        }
                    }

                    broadcastPeerList();
                    broadcast("SYS|JOIN|" + StudyModels.encodeField(this.nickname + " joined the session."));

                    String line;
                    while ((line = in.readLine()) != null) {
                        try {
                            handleClientFrame(line);
                        } catch (RuntimeException ex) {
                            sendLine("SYS|ERROR|" + StudyModels.encodeField("The server could not process your last action."));
                        }
                    }
                } catch (IOException | RuntimeException | OutOfMemoryError ex) {
                    // A normal leave or server shutdown closes the socket first; only report real failures
                    if (running && !socket.isClosed()) {
                        warningHandler.accept("Connection problem with "
                                + (nickname != null ? nickname : "a peer") + ": " + ex.getMessage());
                    }
                } finally {
                    boolean removed;
                    synchronized (clients) {
                        removed = clients.remove(this);
                    }
                    if (removed && nickname != null) {
                        broadcastPeerList();
                        broadcast("SYS|LEAVE|" + StudyModels.encodeField(nickname + " left the session."));
                    }
                    closeQuietly();
                }
            }

            /**
             * Dispatches a decoded client protocol frame (CHAT, CMD, NOTE, QUESTION, MEDIA, REPLY, RESOLVE).
             */
            private void handleClientFrame(String line) {
                String[] parts = line.split("\\|", -1);
                if (parts.length == 0) return;

                switch (parts[0]) {
                    case "CHAT" -> {
                        if (parts.length < 2) return;
                        String msg = StudyModels.decodeField(parts[1]).trim();
                        if (msg.isEmpty()) return;
                        broadcast("CHAT|" + StudyModels.encodeField(nickname) + "|"
                                    + StudyModels.encodeField(avatar) + "|"
                                    + StudyModels.encodeField(StudyModels.nowTime()) + "|"
                                    + StudyModels.encodeField(msg));
                    }
                    case "CMD" -> {
                        if (parts.length < 2) return;
                        String cmd = StudyModels.decodeField(parts[1]).trim();
                        if (cmd.equalsIgnoreCase("/exit")) {
                            closeQuietly();
                        } else if (cmd.toLowerCase().startsWith("/name ")) {
                            String newNick = cmd.substring(6).trim();
                            if (newNick.isEmpty()) {
                                sendLine("SYS|INFO|" + StudyModels.encodeField("New nickname cannot be blank."));
                                return;
                            }
                            synchronized (clients) {
                                if (isNicknameTaken(newNick)) {
                                    sendLine("SYS|INFO|" + StudyModels.encodeField("Nickname '" + newNick + "' is already taken."));
                                    return;
                                }
                                String oldNick = this.nickname;
                                this.nickname = newNick;
                                broadcastPeerList();
                                broadcast("SYS|INFO|" + StudyModels.encodeField(oldNick + " changed nickname to " + newNick + "."));
                            }
                        } else {
                            sendLine("SYS|INFO|" + StudyModels.encodeField("Unknown command. Use /name <newname>, /exit, or /help."));
                        }
                    }
                    case "NOTE", "QUESTION" -> {
                        if (parts.length < 2) return;
                        String text = StudyModels.decodeField(parts[1]).trim();
                        if (text.isEmpty()) return;
                        StudyModels.EntryType type = parts[0].equals("NOTE")
                                ? StudyModels.EntryType.NOTE : StudyModels.EntryType.QUESTION;
                        String id = UUID.randomUUID().toString();
                        StudyModels.BoardEntry entry = new StudyModels.BoardEntry(
                                    id, type, nickname, text, "", "", StudyModels.nowTime(), false
                        );
                        boardHistory.put(id, entry);
                        broadcast(formatEntryFrame(entry));
                        String postedLabel = type == StudyModels.EntryType.NOTE
                                ? nickname + " posted a Note"
                                : nickname + " posted a Question";
                        broadcast("SYS|POST|" + StudyModels.encodeField(postedLabel));
                    }
                    case "MEDIA" -> {
                        if (parts.length < 5) return;
                        StudyModels.EntryType type = parts[1].equals("IMAGE")
                                ? StudyModels.EntryType.IMAGE : StudyModels.EntryType.FILE;
                        String fileName = StudyModels.decodeField(parts[2]);
                        String sizeLabel = StudyModels.decodeField(parts[3]);
                        String payloadB64 = parts[4];
                        String id = UUID.randomUUID().toString();
                        StudyModels.BoardEntry entry = new StudyModels.BoardEntry(
                                    id, type, nickname, sizeLabel, fileName, payloadB64, StudyModels.nowTime(), false
                        );
                        boardHistory.put(id, entry);
                        broadcast(formatEntryFrame(entry));
                    }
                    case "REPLY" -> {
                        if (parts.length < 3) return;
                        String entryId = parts[1];
                        String replyText = StudyModels.decodeField(parts[2]).trim();
                        if (replyText.isEmpty()) return;
                        StudyModels.BoardEntry target = boardHistory.get(entryId);
                        if (target != null && target.type == StudyModels.EntryType.QUESTION) {
                            String ts = StudyModels.nowTime();
                            target.responses.add(new StudyModels.ResponseItem(nickname, replyText, ts));
                            broadcast("REPLY|" + entryId + "|"
                                        + StudyModels.encodeField(nickname) + "|"
                                        + StudyModels.encodeField(replyText) + "|"
                                        + StudyModels.encodeField(ts));
                        }
                    }
                    case "RESOLVE" -> {
                        if (parts.length < 3) return;
                        String entryId = parts[1];
                        boolean resolved = Boolean.parseBoolean(parts[2]);
                        StudyModels.BoardEntry target = boardHistory.get(entryId);
                        if (target != null && target.type == StudyModels.EntryType.QUESTION) {
                            target.resolved = resolved;
                            broadcast("RESOLVE|" + entryId + "|" + resolved);
                        }
                    }
                }
            }

            /**
             * Serializes a BoardEntry into a wire-safe ENTRY frame.
             */
            private String formatEntryFrame(StudyModels.BoardEntry e) {
                return "ENTRY|" + e.id + "|" + e.type.name() + "|"
                        + StudyModels.encodeField(e.author) + "|"
                        + StudyModels.encodeField(e.content) + "|"
                        + StudyModels.encodeField(e.fileName) + "|"
                        + (e.base64Data != null ? e.base64Data : "") + "|"
                        + StudyModels.encodeField(e.timestamp) + "|"
                        + e.resolved;
            }
        }
    }

    /**
     * TCP client for StudyHive that manages connection handshake, outgoing commands/entries,
     * and a background reader thread dispatching events to the UI listener.
     */
    static class StudyClient {


        private final String host;
        private final int port;
        private final String nickname;
        private final String avatar;
        private final HiveListener listener;

        private Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private volatile boolean connected = false;

        /**
         * Initializes a StudyClient with target server address, user profile, and event listener.
         */
        public StudyClient(String host, int port, String nickname, String avatar, HiveListener listener) {
            this.host = host;
            this.port = port;
            this.nickname = nickname;
            this.avatar = avatar;
            this.listener = listener;
        }

        /**
         * Connects to the server, completes the JOIN/WELCOME handshake, and starts the reader thread.
         */
        public void connect() throws IOException {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 4000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            socket.setSoTimeout(5000); // Do not freeze if the other side never answers
            sendRaw("JOIN|" + StudyModels.encodeField(nickname) + "|" + StudyModels.encodeField(avatar));

            String response = in.readLine();
            if (response == null) {
                closeQuietly();
                throw new IOException("Server closed connection during handshake.");
            }
            if (response.startsWith("ERROR|")) {
                String errMsg = StudyModels.decodeField(response.substring("ERROR|".length()));
                closeQuietly();
                throw new IOException(errMsg);
            }

            long initialElapsed = 0L;
            if (response.startsWith("WELCOME|")) {
                String[] wp = response.split("\\|", -1);
                if (wp.length >= 3) {
                    try {
                        initialElapsed = Long.parseLong(wp[2].trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            socket.setSoTimeout(0);
            listener.onSessionSynced(initialElapsed);

            connected = true;
            Thread readerThread = new Thread(this::readLoop, "StudyHive-ClientReader");
            readerThread.setDaemon(true);
            readerThread.start();
        }

        /**
         * Continuously reads incoming protocol lines from the socket until disconnected.
         */
        private void readLoop() {
            try {
                String line;
                while (connected && (line = in.readLine()) != null) {
                    try {
                        dispatchFrame(line);
                    } catch (RuntimeException ex) {
                        listener.onSystemWarning("Received data that could not be read: " + ex.getMessage());
                    }
                }
                if (connected) {
                    connected = false;
                    listener.onDisconnected("Server closed the session.");
                }
            } catch (IOException ex) {
                if (connected) {
                    connected = false;
                    listener.onDisconnected("Lost connection to server.");
                }
            } catch (OutOfMemoryError ex) {
                connected = false;
                listener.onDisconnected("Received a file that was too large for this computer.");
            }
        }

        /**
         * Parses a single incoming protocol frame and invokes the matching listener callback.
         */
        private void dispatchFrame(String line) {
            String[] parts = line.split("\\|", -1);
            if (parts.length == 0) return;

            switch (parts[0]) {
                case "CHAT" -> {
                    if (parts.length >= 5) {
                        listener.onChatMessage(
                                    StudyModels.decodeField(parts[1]),
                            StudyModels.decodeField(parts[2]),
                            StudyModels.decodeField(parts[4]),
                            StudyModels.decodeField(parts[3])
                        );
                    }
                }
                case "ENTRY" -> {
                    if (parts.length >= 9) {
                        StudyModels.EntryType type = StudyModels.EntryType.valueOf(parts[2]);
                        StudyModels.BoardEntry entry = new StudyModels.BoardEntry(
                                    parts[1],
                            type,
                            StudyModels.decodeField(parts[3]),
                            StudyModels.decodeField(parts[4]),
                            StudyModels.decodeField(parts[5]),
                            parts[6],
                            StudyModels.decodeField(parts[7]),
                            Boolean.parseBoolean(parts[8])
                        );
                        listener.onBoardEntryAdded(entry);
                    }
                }
                case "REPLY" -> {
                    if (parts.length >= 5) {
                        listener.onBoardResponseAdded(
                                    parts[1],
                            new StudyModels.ResponseItem(
                                        StudyModels.decodeField(parts[2]),
                                StudyModels.decodeField(parts[3]),
                                StudyModels.decodeField(parts[4])
                            )
                        );
                    }
                }
                case "RESOLVE" -> {
                    if (parts.length >= 3) {
                        listener.onBoardEntryResolved(parts[1], Boolean.parseBoolean(parts[2]));
                    }
                }
                case "PEERS" -> {
                    List<String> peers = new ArrayList<>();
                    if (parts.length >= 2 && !parts[1].isEmpty()) {
                        for (String enc : parts[1].split(",")) {
                            peers.add(StudyModels.decodeField(enc));
                        }
                    }
                    listener.onOnlinePeersUpdated(peers);
                }
                case "SYS" -> {
                    if (parts.length >= 3) {
                        listener.onSystemNotice(parts[1], StudyModels.decodeField(parts[2]));
                    } else if (parts.length >= 2) {
                        listener.onSystemNotice("INFO", StudyModels.decodeField(parts[1]));
                    }
                }
            }
        }

        /**
         * Thread-safely sends a raw protocol line to the server.
         */
        private synchronized void sendRaw(String frame) {
            if (out != null) {
                out.println(frame);
                out.flush();
                // PrintWriter hides write errors, so check for them explicitly
                if (out.checkError() && connected) {
                    listener.onSystemWarning("Could not send. The connection may be lost.");
                }
            }
        }

        /**
         * Sends a standard group chat message.
         */
        public void sendChat(String text) {
            sendRaw("CHAT|" + StudyModels.encodeField(text));
        }
        /**
         * Sends a slash command such as /name or /exit.
         */
        public void sendCommand(String cmd) {
            sendRaw("CMD|" + StudyModels.encodeField(cmd));
        }

        /**
         * Posts a study note to the synchronized board and stream.
         */
        public void sendNote(String text) {
            sendRaw("NOTE|" + StudyModels.encodeField(text));
        }

        /**
         * Posts a study question to the synchronized board and stream.
         */
        public void sendQuestion(String text) {
            sendRaw("QUESTION|" + StudyModels.encodeField(text));
        }

        /**
         * Uploads a Base64-encoded document/file attachment to the session.
         */
        public void sendFile(String fileName, String sizeLabel, String base64Data) {
            sendRaw("MEDIA|FILE|" + StudyModels.encodeField(fileName) + "|"
                        + StudyModels.encodeField(sizeLabel) + "|" + base64Data);
        }

        /**
         * Uploads a Base64-encoded image attachment to the session.
         */
        public void sendImage(String fileName, String sizeLabel, String base64Data) {
            sendRaw("MEDIA|IMAGE|" + StudyModels.encodeField(fileName) + "|"
                        + StudyModels.encodeField(sizeLabel) + "|" + base64Data);
        }

        /**
         * Submits a peer response to a specific question entry.
         */
        public void sendResponse(String entryId, String replyText) {
            sendRaw("REPLY|" + entryId + "|" + StudyModels.encodeField(replyText));
        }

        /**
         * Updates whether a question entry is resolved/marked right.
         */
        public void sendResolve(String entryId, boolean resolved) {
            sendRaw("RESOLVE|" + entryId + "|" + resolved);
        }

        /**
         * Marks the client disconnected and closes the socket quietly.
         */
        public void closeQuietly() {
            connected = false;
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException ex) {
                listener.onSystemWarning("Could not close the connection: " + ex.getMessage());
            }
        }
    }

    /**
     * Shows JOptionPane warning dialogs safely from any thread.
     */
    static class Warn {

        private static final java.util.Set<String> SHOWN =
                java.util.concurrent.ConcurrentHashMap.newKeySet();

        // [MODIFIABLE OK BUTTON COLOR] Dark espresso fill for the warning OK button.
        private static final Color OK_FILL = new Color(0x3B, 0x23, 0x14);

        /** Builds and shows one warning dialog with a dark OK button. */
        private static void open(Component parent, String title, String message) {
            JButton ok = new JButton("OK") {
                @Override
                protected void paintComponent(Graphics g) {
                    // Painted by hand because the Windows theme ignores setBackground
                    g.setColor(getModel().isPressed() ? Color.BLACK : OK_FILL);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    super.paintComponent(g);
                }
            };
            ok.setForeground(Color.WHITE);
            ok.setFont(new Font("SansSerif", Font.BOLD, 13));
            ok.setContentAreaFilled(false);
            ok.setOpaque(false);
            ok.setBorder(new EmptyBorder(6, 24, 6, 24));

            JOptionPane pane = new JOptionPane(message, JOptionPane.WARNING_MESSAGE,
                    JOptionPane.DEFAULT_OPTION, null, new Object[]{ok}, ok);
            ok.addActionListener(e -> pane.setValue(ok));
            JDialog box = pane.createDialog(parent, title);
            box.getRootPane().setDefaultButton(ok); // Enter key presses OK
            box.setVisible(true);
            box.dispose();
        }

        static void show(Component parent, String title, String message) {
            Runnable dialog = () -> open(parent, title, message);
            if (SwingUtilities.isEventDispatchThread()) {
                dialog.run();
            } else {
                SwingUtilities.invokeLater(dialog);
            }
        }

        static void show(Component parent, String title, String message, Throwable ex) {
            String detail = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            show(parent, title, message + "\nDetails: " + detail);
        }

        /** Shows a repeating problem only once. */
        static void once(String key, String title, String message, Throwable ex) {
            if (SHOWN.add(key)) {
                show(null, title, message, ex);
            }
        }
    }
}

/**
 * Callbacks implemented by StudyHiveUI to receive server events.
 */
interface HiveListener {
    void onSessionSynced(long initialSessionElapsedSeconds);
    void onChatMessage(String sender, String avatar, String message, String timestamp);
    void onBoardEntryAdded(StudyHiveUI.StudyModels.BoardEntry entry);
    void onBoardResponseAdded(String entryId, StudyHiveUI.StudyModels.ResponseItem response);
    void onBoardEntryResolved(String entryId, boolean resolved);
    void onOnlinePeersUpdated(List<String> peers);
    void onSystemNotice(String category, String notice);
    void onDisconnected(String reason);
    void onSystemWarning(String message);
}
