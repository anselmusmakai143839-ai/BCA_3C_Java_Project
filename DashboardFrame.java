package JAVA_PROJECT;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URL;
import java.sql.*;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class DashboardFrame extends JFrame {

    private final int userId;
    private final String userName;

    private final PlaceholderField fromField = new PlaceholderField("From");
    private final PlaceholderField toField = new PlaceholderField("To");
    private final JTextField dateField = new PlaceholderField("dd/MM/yyyy");

    private final JSpinner seatSpinner =
            new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));

    private final DefaultTableModel busModel =
            new DefaultTableModel(
                    new String[]{
                            "ID", "Bus Name", "From", "To",
                            "Date", "Time", "Price", "Seats Left", "Type", "Features"
                    }, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final DefaultTableModel bookingModel =
            new DefaultTableModel(
                    new String[]{
                            "Ref", "Type", "Name", "Route", "Date",
                            "Time", "Qty", "Total", "Status"
                    }, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable busTable = new JTable(busModel);
    private final JTable bookingTable = new JTable(bookingModel);

    private final List<String> cities = new ArrayList<>();

    // Filters (left side of the results)
    private final JLabel resultsHeading = new JLabel("Available buses");
    private final RangeSlider priceSlider = new RangeSlider();
    private final JLabel priceMinLabel = new JLabel("\u20B90");
    private final JLabel priceMaxLabel = new JLabel("\u20B90");
    private final FilterChip[] timeChips = {
            new FilterChip("Before 10 AM", new SimpleIcon(SimpleIcon.SUNRISE, 26), 14),
            new FilterChip("10 AM - 5 PM", new SimpleIcon(SimpleIcon.SUN, 26), 14),
            new FilterChip("5 PM - 11 PM", new SimpleIcon(SimpleIcon.SUNSET, 26), 14),
            new FilterChip("After 11 PM", new SimpleIcon(SimpleIcon.MOON, 26), 14)
    };
    private final FilterChip[] busTypeChips = {
            new FilterChip("AC", new SimpleIcon(SimpleIcon.SNOW, 24), 12),
            new FilterChip("Sleeper", new SimpleIcon(SimpleIcon.BED, 24), 12),
            new FilterChip("Seater", new SimpleIcon(SimpleIcon.SEAT, 24), 12),
            new FilterChip("Non AC", new SimpleIcon(SimpleIcon.NOSNOW, 24), 12),
            new FilterChip("Bus Track", new SimpleIcon(SimpleIcon.TRACK, 24), 12),
            new FilterChip("Toilet", new SimpleIcon(SimpleIcon.TOILET, 24), 12),
            new FilterChip("Offers", new SimpleIcon(SimpleIcon.OFFER, 24), 12),
            new FilterChip("New Buses", new SimpleIcon(SimpleIcon.BUS_LINE, 24), 12)
    };
    private TableRowSorter<DefaultTableModel> busSorter;

    // Message shown instead of the table when nothing is found
    private final CardLayout tableLayout = new CardLayout();
    private final JPanel tableHolder = new JPanel(tableLayout);
    private final JLabel noResultsTitle = new JLabel("No buses found");
    private final JLabel noResultsHint = new JLabel(" ");
    private final RoundButton noResultsAction = new RoundButton(
            "Search again", Theme.PRIMARY, Theme.PRIMARY_DARK, Color.WHITE);
    private Runnable noResultsFix;
    private LocalDate firstDate;
    private LocalDate lastDate;
    private boolean hasBusType;

    // Flights, trains and hotels
    private boolean hasTravel;
    private boolean resultsShown;
    private String mode = "BUS";
    private final Map<String, TravelView> views = new HashMap<>();
    private final Map<String, JLabel> modeTabs = new LinkedHashMap<>();
    private JLabel dateCaption;
    private RoundButton swapButton;

    private static final String[][] FLIGHT_PAIRS = {
            {"Rajkot", "Mumbai", "3200"}, {"Ahmedabad", "Mumbai", "3000"},
            {"Ahmedabad", "Delhi", "4200"}, {"Mumbai", "Delhi", "5200"},
            {"Mumbai", "Bengaluru", "4800"}, {"Delhi", "Bengaluru", "6200"},
            {"Hyderabad", "Bengaluru", "3400"}, {"Mumbai", "Hyderabad", "4300"},
            {"Pune", "Delhi", "5000"}, {"Surat", "Mumbai", "2600"},
            {"Vadodara", "Delhi", "4400"}, {"Ahmedabad", "Pune", "3600"}
    };
    private static final String[][] TRAIN_PAIRS = {
            {"Rajkot", "Ahmedabad", "280"}, {"Ahmedabad", "Mumbai", "520"},
            {"Surat", "Mumbai", "300"}, {"Vadodara", "Mumbai", "380"},
            {"Ahmedabad", "Delhi", "900"}, {"Mumbai", "Delhi", "1250"},
            {"Mumbai", "Pune", "240"}, {"Mumbai", "Bengaluru", "1100"},
            {"Hyderabad", "Bengaluru", "650"}, {"Rajkot", "Mumbai", "620"},
            {"Vadodara", "Ahmedabad", "190"}, {"Delhi", "Jaipur", "420"}
    };
    private static final String[] HOTEL_CITIES = {
            "Rajkot", "Ahmedabad", "Surat", "Vadodara", "Mumbai",
            "Pune", "Delhi", "Bengaluru", "Hyderabad", "Jaipur"
    };

    // Results are hidden until the user clicks Search
    private final CardLayout resultsLayout = new CardLayout();
    private final JPanel resultsHolder = new JPanel(resultsLayout);

    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageHolder = new JPanel(pageLayout);

    private JButton navSearch;
    private JButton navBookings;

    // ------------------------------------------------------------------
    // Constructor
    // ------------------------------------------------------------------
    public DashboardFrame(int userId, String userName) {
        this.userId = userId;
        this.userName = userName;

        setTitle("BusTicket - Hello, " + userName);
        setSize(1200, 840);
        setMinimumSize(new Dimension(1000, 700));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        hasBusType = ensureBusTypeColumn();
        hasTravel = false; // flights, trains and hotels are switched off (buses only)

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        setContentPane(root);

        pageHolder.setBackground(Theme.BG);
        pageHolder.add(buildSearchPage(), "search");
        pageHolder.add(buildBookingsPage(), "bookings");

        root.add(buildNavBar(), BorderLayout.NORTH);
        root.add(pageHolder, BorderLayout.CENTER);

        loadCities();
        loadDateRange();
        showPage("search");
    }

    // ------------------------------------------------------------------
    // Navigation bar (red top bar)
    // ------------------------------------------------------------------
    private JPanel buildNavBar() {
        JPanel nav = new JPanel(new BorderLayout());
        nav.setBackground(Theme.PRIMARY);
        nav.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 24));

        JLabel logo = new JLabel("BusTicket");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        logo.setForeground(Color.WHITE);

        navSearch = navButton("Search Buses");
        navBookings = navButton("My Tickets");
        navSearch.addActionListener(e -> showPage("search"));
        navBookings.addActionListener(e -> showPage("bookings"));

        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        center.setOpaque(false);
        center.add(navSearch);
        center.add(navBookings);

        JLabel hello = new JLabel("Hello, " + userName);
        hello.setFont(Theme.BODY_BOLD);
        hello.setForeground(Color.WHITE);

        RoundButton logout = new RoundButton(
                "Logout", Theme.PRIMARY_DARK,
                new Color(0x9E, 0x2F, 0x36), Color.WHITE);
        logout.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));
        logout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 12));
        right.setOpaque(false);
        right.add(hello);
        right.add(logout);

        nav.add(logo, BorderLayout.WEST);
        nav.add(center, BorderLayout.CENTER);
        nav.add(right, BorderLayout.EAST);
        return nav;
    }

    private JButton navButton(String text) {
        JButton b = new JButton(text);
        b.setFont(Theme.BUTTON);
        b.setForeground(Color.WHITE);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void showPage(String name) {
        pageLayout.show(pageHolder, name);

        boolean search = name.equals("search");
        navSearch.setBorder(search ? activeNavBorder() : inactiveNavBorder());
        navBookings.setBorder(search ? inactiveNavBorder() : activeNavBorder());

        if (!search) {
            loadMyBookings();
        }
    }

    private javax.swing.border.Border activeNavBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, Color.WHITE),
                BorderFactory.createEmptyBorder(18, 14, 15, 14));
    }

    private javax.swing.border.Border inactiveNavBorder() {
        return BorderFactory.createEmptyBorder(18, 14, 18, 14);
    }

    // ------------------------------------------------------------------
    // Search page: hero banner + search card + results
    // ------------------------------------------------------------------
    private JComponent buildSearchPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BG);
        page.add(buildHero(), BorderLayout.NORTH);

        styleTable(busTable);
        busTable.removeColumn(busTable.getColumnModel().getColumn(9));
        busTable.setPreferredScrollableViewportSize(new Dimension(700, 480));

        RoundedPanel resultsCard = new RoundedPanel(new BorderLayout(0, 10), 16);
        resultsCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        resultsHeading.setFont(Theme.HEADING);
        resultsHeading.setForeground(Theme.TEXT);

        busSorter = new TableRowSorter<>(busModel);
        Comparator<Object> numeric =
                Comparator.comparingDouble((Object o) -> ((Number) o).doubleValue());
        busSorter.setComparator(0, numeric);
        busSorter.setComparator(6, numeric);
        busSorter.setComparator(7, numeric);
        busTable.setRowSorter(busSorter);

        priceSlider.setOnChange(this::applyFilters);
        for (FilterChip chip : timeChips) {
            chip.addActionListener(e -> applyFilters());
        }
        for (FilterChip chip : busTypeChips) {
            chip.addActionListener(e -> applyFilters());
        }

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel seatBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        seatBox.setOpaque(false);
        JLabel seatLabel = new JLabel("Seats:");
        seatLabel.setFont(Theme.BODY_BOLD);
        seatLabel.setForeground(Theme.TEXT);
        seatSpinner.setFont(Theme.BODY);
        seatBox.add(seatLabel);
        seatBox.add(seatSpinner);

        RoundButton bookButton = new RoundButton(
                "Book Ticket", Theme.PRIMARY, Theme.PRIMARY_DARK, Color.WHITE);
        bookButton.addActionListener(e -> bookTicket());

        bar.add(seatBox, BorderLayout.WEST);
        bar.add(bookButton, BorderLayout.EAST);

        JPanel middle = new JPanel(new BorderLayout(16, 0));
        middle.setOpaque(false);
        middle.add(buildFilterPanel(), BorderLayout.WEST);
        tableHolder.setOpaque(false);
        tableHolder.add(wrapTable(busTable), "table");
        tableHolder.add(buildNoResults(), "none");
        noResultsAction.addActionListener(e -> {
            if (noResultsFix != null) {
                noResultsFix.run();
            }
        });
        middle.add(tableHolder, BorderLayout.CENTER);

        resultsCard.add(resultsHeading, BorderLayout.NORTH);
        resultsCard.add(middle, BorderLayout.CENTER);
        resultsCard.add(bar, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(18, 40, 24, 40));
        resultsHolder.setOpaque(false);
        resultsHolder.add(buildEmptyState(), "empty");
        resultsHolder.add(resultsCard, "results");

        if (hasTravel) {
            for (String kind : new String[]{"FLIGHT", "TRAIN", "HOTEL"}) {
                TravelView travel = new TravelView(kind);
                views.put(kind, travel);
                resultsHolder.add(travel.build(), kind);
            }
        }
        resultsLayout.show(resultsHolder, "empty");

        body.add(resultsHolder, BorderLayout.CENTER);

        page.add(body, BorderLayout.CENTER);

        JScrollPane pageScroll = new JScrollPane(page,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.BG);
        pageScroll.getVerticalScrollBar().setUnitIncrement(24);
        return pageScroll;
    }

    private JPanel buildHero() {
        HeroPanel hero = new HeroPanel(loadHeroImage());
        hero.setLayout(new GridBagLayout());
        hero.setBorder(BorderFactory.createEmptyBorder(26, 40, 26, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        JLabel title = new JLabel("Book bus tickets online");
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        gbc.gridy = 0;
        hero.add(title, gbc);

        JLabel subtitle = new JLabel("Choose your route, pick a date and book in seconds.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        subtitle.setForeground(new Color(255, 255, 255, 230));
        gbc.gridy = 1;
        gbc.insets = new Insets(4, 0, 18, 0);
        hero.add(subtitle, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        hero.add(buildSearchCard(), gbc);

        return hero;
    }

    private static final Color SEG_BG = new Color(0xF3, 0xF5, 0xF4);
    private static final Color SEG_HOVER = new Color(0xE6, 0xEA, 0xE8);
    private static final Color ICON_DARK = new Color(0x4A, 0x4F, 0x55);
    private static final Color FILTER_GRAY = new Color(0x5F, 0x65, 0x6B);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private JPanel buildSearchCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 16);
        card.setBorder(BorderFactory.createEmptyBorder(14, 20, 20, 20));

        // ---- Top row: mode tabs + tagline ----
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 22, 0));
        tabs.setOpaque(false);
        tabs.add(modeTab("BUS", "Buses", new SimpleIcon(SimpleIcon.BUS, 40, true)));

        JLabel tagline = new JLabel("Fast and easy bus ticket booking");
        tagline.setFont(Theme.BODY_BOLD);
        tagline.setForeground(Theme.TEXT);

        RoundButton clear = chip("Clear");
        clear.addActionListener(e -> {
            fromField.setText("");
            toField.setText("");
            dateField.setText("");
            clearFilters();
            for (TravelView travel : views.values()) {
                travel.clearFilters();
            }
            resultsShown = false;
            resultsLayout.show(resultsHolder, "empty");
        });

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        topRight.setOpaque(false);
        topRight.add(tagline);
        topRight.add(clear);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(tabs, BorderLayout.WEST);
        top.add(topRight, BorderLayout.EAST);

        // ---- Search bar: From | To | Departure | Today | Tomorrow | Search ----
        fromField.addActionListener(e -> doSearch());
        toField.addActionListener(e -> doSearch());
        dateField.addActionListener(e -> doSearch());

        JPanel fromSeg = segment(new SimpleIcon(SimpleIcon.ARROW, 24), null, fromField);
        JPanel toSeg = segment(new SimpleIcon(SimpleIcon.PIN, 24), null, toField);
        dateCaption = new JLabel("Departure");
        dateCaption.setFont(Theme.SMALL);
        dateCaption.setForeground(Theme.TEXT_MUTED);
        JPanel dateSeg = segmentLabeled(
                new SimpleIcon(SimpleIcon.CALENDAR, 24), dateCaption, dateField);

        // Click From / To to see the list of cities
        attachCityPicker(fromField, fromSeg);
        attachCityPicker(toField, toSeg);

        RoundButton swap = new RoundButton(
                "", Color.WHITE, new Color(0xF0, 0xF0, 0xF0), ICON_DARK);
        swap.setFont(new Font("Segoe UI", Font.BOLD, 17));
        swap.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        swap.setOutline(new Color(0xD5, 0xD9, 0xD7));
        swap.setPreferredSize(new Dimension(40, 40));
        swap.setIcon(new SimpleIcon(SimpleIcon.SWAP, 22));
        swapButton = swap;
        swap.addActionListener(e -> {
            String temp = fromField.getText();
            fromField.setText(toField.getText());
            toField.setText(temp);
            if (resultsShown) {
                doSearch();
            }
        });

        RoundButton today = segmentButton("Today");
        today.addActionListener(e -> pickDate(LocalDate.now()));

        RoundButton tomorrow = segmentButton("Tomorrow");
        tomorrow.addActionListener(e -> pickDate(LocalDate.now().plusDays(1)));

        RoundButton searchButton = new RoundButton(
                "Search  \u203A", Theme.PRIMARY, Theme.PRIMARY_DARK, Color.WHITE);
        searchButton.setArc(0);
        searchButton.setFont(new Font("Segoe UI", Font.BOLD, 24));
        searchButton.setBorder(BorderFactory.createEmptyBorder(10, 34, 10, 34));
        searchButton.addActionListener(e -> doSearch());

        // The gray bar with rounded outer corners
        JPanel row = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintChildren(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setClip(new RoundRectangle2D.Float(
                        0, 0, getWidth(), getHeight(), 18, 18));
                super.paintChildren(g2);
                g2.dispose();
            }
        };
        row.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridy = 0;

        addCell(row, fromSeg, g, 0, 3.0);
        addCell(row, toSeg, g, 1, 3.0);
        addCell(row, dateSeg, g, 2, 2.2);
        addCell(row, today, g, 3, 1.0);
        addCell(row, tomorrow, g, 4, 1.3);
        addCell(row, searchButton, g, 5, 1.7);

        // The swap button sits on top of the divider between From and To
        JPanel host = new JPanel((LayoutManager) null) {
            @Override
            public Dimension getPreferredSize() {
                return row.getPreferredSize();
            }

            @Override
            public Dimension getMinimumSize() {
                return row.getPreferredSize();
            }

            @Override
            public void doLayout() {
                int w = getWidth();
                int h = getHeight();
                row.setBounds(0, 0, w, h);
                row.doLayout();
                int size = swap.getPreferredSize().width;
                swap.setBounds(toSeg.getX() - size / 2, (h - size) / 2, size, size);
            }
        };
        host.setOpaque(false);
        host.add(swap);
        host.add(row);

        card.add(top, BorderLayout.NORTH);
        card.add(host, BorderLayout.CENTER);
        return card;
    }

    private JLabel modeTab(String key, String text, Icon icon) {
        JLabel tab = new JLabel(text, icon, SwingConstants.LEFT);
        tab.setIconTextGap(10);
        tab.setCursor(new Cursor(Cursor.HAND_CURSOR));
        tab.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                setMode(key);
            }
        });
        modeTabs.put(key, tab);
        styleTab(tab, key.equals(mode));
        return tab;
    }

    private void styleTab(JLabel tab, boolean active) {
        tab.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 17));
        tab.setForeground(active ? Theme.TEXT : new Color(0x5F, 0x6B, 0x7A));

        if (active) {
            tab.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.PRIMARY),
                    BorderFactory.createEmptyBorder(0, 6, 8, 14)));
        } else {
            tab.setBorder(BorderFactory.createEmptyBorder(0, 6, 11, 14));
        }
    }

    // Switch between Buses, Flights, Trains and Hotels
    private void setMode(String newMode) {
        if (!newMode.equals("BUS") && !hasTravel) {
            JOptionPane.showMessageDialog(this,
                    "Flights, trains and hotels need permission to create " +
                            "tables in your database.");
            return;
        }

        mode = newMode;
        for (Map.Entry<String, JLabel> entry : modeTabs.entrySet()) {
            styleTab(entry.getValue(), entry.getKey().equals(newMode));
        }

        boolean stay = newMode.equals("HOTEL");
        fromField.setHint(stay ? "City" : "From");
        toField.setHint(stay ? "Hotel name" : "To");
        dateCaption.setText(stay ? "Check-in" : "Departure");
        if (swapButton != null) {
            swapButton.setVisible(!stay);
        }

        loadCitiesFor(newMode);
        resultsLayout.show(resultsHolder, "empty");
    }

    private void addCell(JPanel row, JComponent c, GridBagConstraints g,
                         int x, double weight) {
        g.gridx = x;
        g.weightx = weight;
        g.insets = new Insets(0, x == 0 ? 0 : 1, 0, x == 5 ? 0 : 1);
        row.add(c, g);
    }

    private RoundButton chip(String text) {
        RoundButton b = new RoundButton(
                text, Theme.PRIMARY_LIGHT,
                new Color(0xF8, 0xD7, 0xDA), Theme.PRIMARY_DARK);
        b.setFont(Theme.SMALL);
        b.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 14));
        return b;
    }

    private RoundButton segmentButton(String text) {
        RoundButton b = new RoundButton(text, SEG_BG, SEG_HOVER, Theme.TEXT);
        b.setArc(0);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        return b;
    }

    // One gray cell of the search bar: icon + (optional caption) + text field
    private JPanel segment(Icon icon, String caption, JTextField field) {
        JLabel cap = null;
        if (caption != null) {
            cap = new JLabel(caption);
            cap.setFont(Theme.SMALL);
            cap.setForeground(Theme.TEXT_MUTED);
        }
        return segmentLabeled(icon, cap, field);
    }

    private JPanel segmentLabeled(Icon icon, JLabel cap, JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.PRIMARY);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);

        if (cap != null) {
            center.add(cap, BorderLayout.NORTH);
        }
        center.add(field, BorderLayout.CENTER);

        JPanel seg = new JPanel(new BorderLayout(10, 0));
        seg.setBackground(SEG_BG);
        seg.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        seg.add(new JLabel(icon), BorderLayout.WEST);
        seg.add(center, BorderLayout.CENTER);
        return seg;
    }

    // ------------------------------------------------------------------
    // City list popup
    // ------------------------------------------------------------------
    private void attachCityPicker(JTextField field, JComponent anchor) {
        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showCityPopup(field, anchor);
            }
        };
        field.addMouseListener(click);
        anchor.addMouseListener(click);
    }

    private void showCityPopup(JTextField field, JComponent anchor) {
        List<String> options = cities;

        // Only offer cities that really have a bus together with the other city
        if (mode.equals("BUS")) {
            if (field == toField && !fromField.getText().trim().isEmpty()) {
                List<String> related = loadRelatedCities(
                        "destination", "source", fromField.getText().trim());
                if (!related.isEmpty()) {
                    options = related;
                }
            } else if (field == fromField && !toField.getText().trim().isEmpty()) {
                List<String> related = loadRelatedCities(
                        "source", "destination", toField.getText().trim());
                if (!related.isEmpty()) {
                    options = related;
                }
            }
        }

        if (options.isEmpty()) {
            return;
        }

        JList<String> list = new JList<>(options.toArray(new String[0]));
        list.setFont(Theme.BODY);
        list.setFixedCellHeight(32);
        list.setSelectionBackground(Theme.PRIMARY_LIGHT);
        list.setSelectionForeground(Theme.PRIMARY_DARK);
        list.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        int rows = Math.min(options.size(), 10);
        scroll.setPreferredSize(new Dimension(
                Math.max(anchor.getWidth(), 240), rows * 32 + 4));

        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createEmptyBorder());
        menu.add(scroll);

        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int index = list.locationToIndex(e.getPoint());
                if (index >= 0) {
                    String city = list.getModel().getElementAt(index);
                    menu.setVisible(false);
                    citySelected(field, city);
                }
            }
        });

        menu.show(anchor, 0, anchor.getHeight());
    }

    // A city was chosen from the list: fill it in and show the buses right away
    private void citySelected(JTextField field, String city) {
        field.setText(city);

        JTextField other = field == fromField ? toField : fromField;
        if (other.getText().trim().equalsIgnoreCase(city)) {
            other.setText("");
        }

        doSearch();
    }

    private void pickDate(LocalDate date) {
        dateField.setText(date.format(DATE_FMT));
        if (resultsShown) {
            doSearch();
        }
    }

    // Cities that have a bus with the given city (e.g. all destinations from Rajkot)
    private List<String> loadRelatedCities(String column, String otherColumn,
                                           String value) {
        List<String> result = new ArrayList<>();

        String sql = "SELECT DISTINCT " + column + " FROM buses WHERE LOWER("
                + otherColumn + ") = LOWER(?) ORDER BY " + column;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, value);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(rs.getString(1));
                }
            }

        } catch (SQLException ex) {
            System.err.println("Could not load cities: " + ex.getMessage());
        }
        return result;
    }

    private void loadCities() {
        loadCitiesFor("BUS");
    }

    private void loadCitiesFor(String which) {
        cities.clear();

        String sql;
        switch (which) {
            case "FLIGHT":
                sql = "SELECT DISTINCT source AS city FROM flights " +
                        "UNION SELECT DISTINCT destination FROM flights " +
                        "ORDER BY city";
                break;
            case "TRAIN":
                sql = "SELECT DISTINCT source AS city FROM trains " +
                        "UNION SELECT DISTINCT destination FROM trains " +
                        "ORDER BY city";
                break;
            case "HOTEL":
                sql = "SELECT DISTINCT city FROM hotels ORDER BY city";
                break;
            default:
                sql = "SELECT DISTINCT source AS city FROM buses " +
                        "UNION SELECT DISTINCT destination FROM buses " +
                        "ORDER BY city";
                break;
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                cities.add(rs.getString(1));
            }

        } catch (SQLException ex) {
            System.err.println("Could not load cities: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // My Tickets page
    // ------------------------------------------------------------------
    private JPanel buildBookingsPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BG);
        page.setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));

        styleTable(bookingTable);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10), 16);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel heading = new JLabel("My Tickets");
        heading.setFont(Theme.HEADING);
        heading.setForeground(Theme.TEXT);

        RoundButton cancelButton = new RoundButton(
                "Cancel Ticket", Theme.PRIMARY_LIGHT,
                new Color(0xF8, 0xD7, 0xDA), Theme.PRIMARY_DARK);
        cancelButton.addActionListener(e -> cancelTicket());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bottom.setOpaque(false);
        bottom.add(cancelButton);

        card.add(heading, BorderLayout.NORTH);
        card.add(wrapTable(bookingTable), BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        page.add(card, BorderLayout.CENTER);
        return page;
    }

    // ------------------------------------------------------------------
    // Table styling
    // ------------------------------------------------------------------
    private JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFont(Theme.BODY);
        table.setBackground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new StripedRenderer());

        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(0).setMaxWidth(110);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 40));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {

                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        t, value, false, false, row, column);
                label.setOpaque(true);
                label.setBackground(Theme.PRIMARY);
                label.setForeground(Color.WHITE);
                label.setFont(Theme.BODY_BOLD);
                label.setHorizontalAlignment(SwingConstants.LEFT);
                label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return label;
            }
        });
    }

    private static String money(double value) {
        return "\u20B9" + new DecimalFormat("#,##0").format(value);
    }

    // ------------------------------------------------------------------
    // Filters sidebar (price range + departure time)
    // ------------------------------------------------------------------
    private JComponent buildFilterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTH;

        // Header: Filters ........ Clear All
        JLabel title = new JLabel("Filters");
        title.setFont(new Font("Segoe UI", Font.PLAIN, 22));
        title.setForeground(FILTER_GRAY);

        JButton clearAll = new JButton("Clear All");
        clearAll.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        clearAll.setForeground(new Color(0xA4, 0xA8, 0xAD));
        clearAll.setOpaque(false);
        clearAll.setContentAreaFilled(false);
        clearAll.setBorderPainted(false);
        clearAll.setFocusPainted(false);
        clearAll.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clearAll.addActionListener(e -> clearFilters());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(clearAll, BorderLayout.EAST);

        g.gridy = 0;
        g.insets = new Insets(0, 0, 10, 0);
        panel.add(header, g);

        JSeparator line = new JSeparator();
        line.setForeground(new Color(0xE6, 0xE6, 0xE6));
        g.gridy = 1;
        g.insets = new Insets(0, 0, 10, 0);
        panel.add(line, g);

        // Bus type and features
        if (hasBusType) {
            g.gridy = 2;
            g.insets = new Insets(10, 0, 12, 0);
            panel.add(sectionLabel("Bus Type"), g);

            JPanel typeGrid = new JPanel(new GridLayout(2, 4, 8, 8));
            typeGrid.setOpaque(false);
            for (FilterChip chip : busTypeChips) {
                typeGrid.add(chip);
            }

            g.gridy = 3;
            g.insets = new Insets(0, 0, 26, 0);
            panel.add(typeGrid, g);
        }

        // Price range
        g.gridy = 4;
        g.insets = new Insets(0, 0, 14, 0);
        panel.add(sectionLabel("Price Range"), g);

        g.gridy = 5;
        g.insets = new Insets(0, 0, 0, 0);
        panel.add(priceSlider, g);

        priceMinLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        priceMinLabel.setForeground(Theme.TEXT);
        priceMaxLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        priceMaxLabel.setForeground(Theme.TEXT);
        priceMaxLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel priceLabels = new JPanel(new GridLayout(1, 2));
        priceLabels.setOpaque(false);
        priceLabels.add(priceMinLabel);
        priceLabels.add(priceMaxLabel);

        g.gridy = 6;
        g.insets = new Insets(0, 4, 0, 4);
        panel.add(priceLabels, g);

        // Departure time
        g.gridy = 7;
        g.insets = new Insets(26, 0, 12, 0);
        panel.add(sectionLabel("Departure Time"), g);

        JPanel timeGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        timeGrid.setOpaque(false);
        for (FilterChip chip : timeChips) {
            timeGrid.add(chip);
        }

        g.gridy = 8;
        g.insets = new Insets(0, 0, 10, 0);
        panel.add(timeGrid, g);

        // Filler pushes everything to the top
        g.gridy = 9;
        g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        g.insets = new Insets(0, 0, 0, 0);
        panel.add(Box.createVerticalGlue(), g);

        return panel;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        label.setForeground(FILTER_GRAY);
        return label;
    }

    // After each search, fit the price slider to the buses that were found
    private void updatePriceRange() {
        int lo = 0;
        int hi = 0;
        boolean any = false;

        for (int i = 0; i < busModel.getRowCount(); i++) {
            double price = ((Number) busModel.getValueAt(i, 6)).doubleValue();
            int floor = (int) Math.floor(price);
            int ceil = (int) Math.ceil(price);
            if (!any) {
                lo = floor;
                hi = ceil;
                any = true;
            } else {
                lo = Math.min(lo, floor);
                hi = Math.max(hi, ceil);
            }
        }

        priceSlider.setRange(lo, hi);
        applyFilters();
    }

    private void clearFilters() {
        for (FilterChip chip : timeChips) {
            chip.setSelected(false);
        }
        for (FilterChip chip : busTypeChips) {
            chip.setSelected(false);
        }
        priceSlider.reset();
        applyFilters();
    }

    private void applyFilters() {
        if (busSorter == null) {
            return;
        }

        final int low = priceSlider.getLow();
        final int high = priceSlider.getHigh();

        final boolean[] on = new boolean[timeChips.length];
        boolean anyTime = false;
        for (int i = 0; i < timeChips.length; i++) {
            on[i] = timeChips[i].isSelected();
            anyTime = anyTime || on[i];
        }
        final boolean useTime = anyTime;

        final boolean acOn = busTypeChips[0].isSelected();
        final boolean sleeperOn = busTypeChips[1].isSelected();
        final boolean seaterOn = busTypeChips[2].isSelected();
        final boolean nonAcOn = busTypeChips[3].isSelected();
        final boolean trackOn = busTypeChips[4].isSelected();
        final boolean toiletOn = busTypeChips[5].isSelected();
        final boolean offersOn = busTypeChips[6].isSelected();
        final boolean newOn = busTypeChips[7].isSelected();

        priceMinLabel.setText("\u20B9" + low);
        priceMaxLabel.setText("\u20B9" + high);

        busSorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(
                    Entry<? extends DefaultTableModel, ? extends Integer> entry) {

                double price = ((Number) entry.getValue(6)).doubleValue();
                if (price < low || price > high) {
                    return false;
                }

                if (hasBusType) {
                    String type = String.valueOf(entry.getValue(8));
                    boolean isAc = type.startsWith("AC");
                    boolean isSleeper = type.endsWith("Sleeper");

                    if ((acOn || nonAcOn)
                            && !((acOn && isAc) || (nonAcOn && !isAc))) {
                        return false;
                    }
                    if ((sleeperOn || seaterOn)
                            && !((sleeperOn && isSleeper) || (seaterOn && !isSleeper))) {
                        return false;
                    }
                }

                if (hasBusType) {
                    String features = String.valueOf(entry.getValue(9));
                    if (trackOn && !features.contains("TRACK")) {
                        return false;
                    }
                    if (toiletOn && !features.contains("TOILET")) {
                        return false;
                    }
                    if (offersOn && !features.contains("OFFER")) {
                        return false;
                    }
                    if (newOn && !features.contains("NEW")) {
                        return false;
                    }
                }

                if (!useTime) {
                    return true;
                }
                int bucket = timeBucket(String.valueOf(entry.getValue(5)));
                return bucket >= 0 && on[bucket];
            }
        });

        resultsHeading.setText("Available buses (" + busTable.getRowCount() + ")");
        updateNoResults();
    }

    // 0 = before 10 AM, 1 = 10 AM - 5 PM, 2 = 5 PM - 11 PM, 3 = after 11 PM
    private static int timeBucket(String time) {
        try {
            int hour = Integer.parseInt(time.substring(0, 2));
            int minute = Integer.parseInt(time.substring(3, 5));
            int total = hour * 60 + minute;

            if (total < 600) {
                return 0;
            }
            if (total < 1020) {
                return 1;
            }
            if (total < 1380) {
                return 2;
            }
            return 3;
        } catch (RuntimeException ex) {
            return -1;
        }
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text, DATE_FMT);
        } catch (DateTimeParseException ignored) {
            // try the ISO format next
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    // Search button: show the results area (with filters), then load buses
    private void doSearch() {
        if (mode.equals("BUS")) {
            String from = fromField.getText().trim();
            String to = toField.getText().trim();

            if (!from.isEmpty() && from.equalsIgnoreCase(to)) {
                JOptionPane.showMessageDialog(this,
                        "From and To cannot be the same city. "
                                + "Please choose a different destination.");
                return;
            }

            resultsShown = true;
            resultsLayout.show(resultsHolder, "results");
            searchBuses();
            return;
        }

        TravelView travel = views.get(mode);
        if (travel != null) {
            resultsLayout.show(resultsHolder, mode);
            travel.search();
        }
    }

    private JPanel buildEmptyState() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;

        g.gridy = 0;
        g.insets = new Insets(0, 0, 12, 0);
        p.add(new JLabel(new SimpleIcon(SimpleIcon.BUS, 56)), g);

        JLabel title = new JLabel("Where do you want to go?");
        title.setFont(Theme.HEADING);
        title.setForeground(Theme.TEXT);
        g.gridy = 1;
        g.insets = new Insets(0, 0, 4, 0);
        p.add(title, g);

        JLabel hint = new JLabel(
                "Choose your route above and click Search to see available buses.");
        hint.setFont(Theme.BODY);
        hint.setForeground(Theme.TEXT_MUTED);
        g.gridy = 2;
        g.insets = new Insets(0, 0, 0, 0);
        p.add(hint, g);

        return p;
    }

    // ------------------------------------------------------------------
    // Flights, trains, hotels: tables, sample data and cancelling
    // ------------------------------------------------------------------
    private boolean ensureTravelTables() {
        String routeColumns =
                "(id INT AUTO_INCREMENT PRIMARY KEY, " +
                        "carrier VARCHAR(60) NOT NULL, code VARCHAR(20) NOT NULL, " +
                        "source VARCHAR(60) NOT NULL, destination VARCHAR(60) NOT NULL, " +
                        "travel_date DATE NOT NULL, departure_time VARCHAR(5) NOT NULL, " +
                        "arrival_time VARCHAR(5) NOT NULL, travel_class VARCHAR(20) NOT NULL, " +
                        "price DOUBLE NOT NULL, available_seats INT NOT NULL)";

        try (Connection conn = DatabaseConnection.getConnection()) {

            try (Statement st = conn.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS flights " + routeColumns);
                st.executeUpdate("CREATE TABLE IF NOT EXISTS trains " + routeColumns);
                st.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS hotels (" +
                                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                                "hotel_name VARCHAR(80) NOT NULL, city VARCHAR(60) NOT NULL, " +
                                "room_type VARCHAR(30) NOT NULL, rating DOUBLE NOT NULL, " +
                                "price_per_night DOUBLE NOT NULL, rooms_available INT NOT NULL)");
                st.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS travel_bookings (" +
                                "id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, " +
                                "kind VARCHAR(10) NOT NULL, item_id INT NOT NULL, " +
                                "title VARCHAR(100), route_info VARCHAR(120), " +
                                "travel_date DATE, travel_time VARCHAR(10), " +
                                "quantity INT NOT NULL, nights INT NOT NULL DEFAULT 1, " +
                                "total_price DOUBLE NOT NULL, " +
                                "status VARCHAR(12) NOT NULL DEFAULT 'BOOKED', " +
                                "booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            }

            if (isTableEmpty(conn, "flights")) {
                seedRoutes(conn, "flights", true);
            }
            if (isTableEmpty(conn, "trains")) {
                seedRoutes(conn, "trains", false);
            }
            if (isTableEmpty(conn, "hotels")) {
                seedHotels(conn);
            }
            return true;

        } catch (SQLException ex) {
            System.err.println("Travel tables not available: " + ex.getMessage());
            return false;
        }
    }

    private boolean isTableEmpty(Connection conn, String table) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    // Sample flights or trains for the next 30 days (generated once)
    private void seedRoutes(Connection conn, String table, boolean flights)
            throws SQLException {

        String[][] pairs = flights ? FLIGHT_PAIRS : TRAIN_PAIRS;

        String[][] carriers = flights
                ? new String[][]{{"IndiGo", "6E"}, {"Air India", "AI"},
                {"Akasa Air", "QP"}, {"SpiceJet", "SG"}}
                : new String[][]{{"Saurashtra Express", "19"}, {"Duronto Express", "12"},
                {"Shatabdi Express", "12"}, {"Rajdhani Express", "12"},
                {"Intercity Express", "22"}, {"Garib Rath", "12"}};

        String[] classes = flights
                ? new String[]{"Economy", "Economy", "Premium", "Business"}
                : new String[]{"Sleeper", "AC 3 Tier", "AC 2 Tier", "AC First"};
        double[] multiplier = flights
                ? new double[]{1.0, 1.0, 1.35, 2.2}
                : new double[]{1.0, 1.9, 2.7, 4.4};

        String sql = "INSERT INTO " + table +
                " (carrier, code, source, destination, travel_date, " +
                "departure_time, arrival_time, travel_class, price, " +
                "available_seats) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Random random = new Random(42);
        LocalDate start = LocalDate.now();

        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int count = 0;

            for (String[] pair : pairs) {
                double base = Double.parseDouble(pair[2]);

                for (int direction = 0; direction < 2; direction++) {
                    String from = direction == 0 ? pair[0] : pair[1];
                    String to = direction == 0 ? pair[1] : pair[0];

                    for (int day = 0; day < 30; day++) {
                        for (int k = 0; k < 3; k++) {
                            String[] carrier = carriers[random.nextInt(carriers.length)];
                            int classIndex = random.nextInt(classes.length);

                            int depHour = 5 + random.nextInt(18);
                            int depMinute = random.nextInt(4) * 15;
                            int duration = flights
                                    ? 80 + random.nextInt(100)
                                    : 180 + random.nextInt(420);
                            int arrival = (depHour * 60 + depMinute + duration) % (24 * 60);

                            double price = Math.round(base * multiplier[classIndex]
                                    * (0.85 + random.nextDouble() * 0.4) / 10.0) * 10.0;

                            int number = 100 + random.nextInt(900);
                            String code = flights ? carrier[1] + "-" + number
                                    : carrier[1] + number;

                            ps.setString(1, carrier[0]);
                            ps.setString(2, code);
                            ps.setString(3, from);
                            ps.setString(4, to);
                            ps.setString(5, start.plusDays(day).toString());
                            ps.setString(6, String.format("%02d:%02d", depHour, depMinute));
                            ps.setString(7, String.format("%02d:%02d",
                                    arrival / 60, arrival % 60));
                            ps.setString(8, classes[classIndex]);
                            ps.setDouble(9, price);
                            ps.setInt(10, (flights ? 15 : 30) + random.nextInt(flights ? 120 : 150));
                            ps.addBatch();

                            if (++count % 500 == 0) {
                                ps.executeBatch();
                            }
                        }
                    }
                }
            }

            ps.executeBatch();
            conn.commit();

        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // Sample hotels (generated once)
    private void seedHotels(Connection conn) throws SQLException {
        String[] patterns = {
                "Grand %s Residency", "%s Comfort Inn", "Hotel Sunrise %s",
                "The %s Palace", "%s Business Suites", "Royal Orchid %s"
        };
        String[] roomTypes = {"Standard", "Deluxe", "Suite"};

        String sql = "INSERT INTO hotels (hotel_name, city, room_type, rating, " +
                "price_per_night, rooms_available) VALUES (?, ?, ?, ?, ?, ?)";

        Random random = new Random(7);

        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            for (String city : HOTEL_CITIES) {
                for (int i = 0; i < 5; i++) {
                    ps.setString(1, String.format(patterns[i], city));
                    ps.setString(2, city);
                    ps.setString(3, roomTypes[random.nextInt(roomTypes.length)]);
                    ps.setDouble(4, Math.round((3.2 + random.nextDouble() * 1.6) * 10) / 10.0);
                    ps.setDouble(5, Math.round((1200 + random.nextDouble() * 5000) / 50.0) * 50.0);
                    ps.setInt(6, 5 + random.nextInt(30));
                    ps.addBatch();
                }
            }

            ps.executeBatch();
            conn.commit();

        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // Cancel a flight, train or hotel booking and give the seats/rooms back
    private void cancelTravelBooking(int bookingId) {

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                String kind;
                int itemId;
                int quantity;

                String selectSql =
                        "SELECT kind, item_id, quantity FROM travel_bookings " +
                                "WHERE id = ? AND user_id = ? AND status = 'BOOKED'";

                try (PreparedStatement select = conn.prepareStatement(selectSql)) {
                    select.setInt(1, bookingId);
                    select.setInt(2, userId);

                    try (ResultSet rs = select.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(
                                    this, "Ticket not found or already cancelled.");
                            return;
                        }

                        kind = rs.getString("kind");
                        itemId = rs.getInt("item_id");
                        quantity = rs.getInt("quantity");
                    }
                }

                String cancelSql =
                        "UPDATE travel_bookings SET status = 'CANCELLED' " +
                                "WHERE id = ? AND user_id = ? AND status = 'BOOKED'";

                try (PreparedStatement cancel = conn.prepareStatement(cancelSql)) {
                    cancel.setInt(1, bookingId);
                    cancel.setInt(2, userId);

                    if (cancel.executeUpdate() == 0) {
                        conn.rollback();
                        JOptionPane.showMessageDialog(
                                this, "Failed to cancel the ticket.");
                        return;
                    }
                }

                String table = kind.equals("FLIGHT") ? "flights"
                        : kind.equals("TRAIN") ? "trains" : "hotels";
                String column = kind.equals("HOTEL") ? "rooms_available"
                        : "available_seats";

                String giveBackSql = "UPDATE " + table + " SET " + column + " = "
                        + column + " + ? WHERE id = ?";

                try (PreparedStatement giveBack = conn.prepareStatement(giveBackSql)) {
                    giveBack.setInt(1, quantity);
                    giveBack.setInt(2, itemId);
                    giveBack.executeUpdate();
                }

                conn.commit();

                JOptionPane.showMessageDialog(
                        this, "Booking cancelled successfully.");

                loadMyBookings();
                for (TravelView travel : views.values()) {
                    travel.reload();
                }

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this, "Failed to cancel booking: " + ex.getMessage());
        }
    }

    // Adds the bus_type and features columns to the buses table if they do not
    // exist yet. Existing buses get sample values so the filters can be used.
    private boolean ensureBusTypeColumn() {
        try (Connection conn = DatabaseConnection.getConnection()) {

            addColumnIfMissing(conn, "bus_type", "VARCHAR(30) NULL");
            addColumnIfMissing(conn, "features", "VARCHAR(60) NULL");

            try (Statement st = conn.createStatement()) {
                st.executeUpdate(
                        "UPDATE buses SET bus_type = ELT(MOD(id, 4) + 1, " +
                                "'AC Seater', 'Non-AC Seater', " +
                                "'AC Sleeper', 'Non-AC Sleeper') " +
                                "WHERE bus_type IS NULL");

                st.executeUpdate(
                        "UPDATE buses SET features = CONCAT_WS(',', " +
                                "IF(MOD(id, 2) = 0, 'TRACK', NULL), " +
                                "IF(MOD(id, 3) <> 1, 'TOILET', NULL), " +
                                "IF(MOD(id, 5) = 0, 'OFFER', NULL), " +
                                "IF(MOD(id, 7) < 3, 'NEW', NULL)) " +
                                "WHERE features IS NULL");
            }
            return true;

        } catch (SQLException ex) {
            System.err.println("Bus type columns not available: " + ex.getMessage());
            return false;
        }
    }

    private void addColumnIfMissing(Connection conn, String column,
                                    String definition) throws SQLException {
        boolean exists;
        try (ResultSet rs = conn.getMetaData()
                .getColumns(conn.getCatalog(), null, "buses", column)) {
            exists = rs.next();
        }

        if (!exists) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate(
                        "ALTER TABLE buses ADD COLUMN " + column + " " + definition);
            }
        }
    }

    // ------------------------------------------------------------------
    // "Nothing found" message (instead of an empty table)
    // ------------------------------------------------------------------
    private JPanel buildNoResults() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        noResultsTitle.setFont(Theme.HEADING);
        noResultsTitle.setForeground(Theme.TEXT);
        noResultsHint.setFont(Theme.BODY);
        noResultsHint.setForeground(Theme.TEXT_MUTED);

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;

        g.gridy = 0;
        g.insets = new Insets(0, 0, 12, 0);
        p.add(new JLabel(new SimpleIcon(SimpleIcon.BUS, 48)), g);

        g.gridy = 1;
        g.insets = new Insets(0, 0, 4, 0);
        p.add(noResultsTitle, g);

        g.gridy = 2;
        g.insets = new Insets(0, 0, 16, 0);
        p.add(noResultsHint, g);

        g.gridy = 3;
        g.insets = new Insets(0, 0, 0, 0);
        p.add(noResultsAction, g);

        return p;
    }

    private void updateNoResults() {
        if (busTable.getRowCount() > 0) {
            tableLayout.show(tableHolder, "table");
            return;
        }

        boolean databaseEmpty = busModel.getRowCount() == 0;

        if (!databaseEmpty) {
            // Buses were found, but the filters hide all of them
            noResultsTitle.setText("No buses match your filters");
            noResultsHint.setText(
                    "Try removing a bus type, price or departure time filter.");
            noResultsAction.setText("Clear filters");
            noResultsFix = this::clearFilters;

        } else if (!dateField.getText().trim().isEmpty()) {
            noResultsTitle.setText("No buses found for this date");
            String range = (firstDate != null && lastDate != null)
                    ? "Buses are available from " + firstDate.format(DATE_FMT)
                    + " to " + lastDate.format(DATE_FMT) + "."
                    : "Try another date.";
            noResultsHint.setText(range);
            noResultsAction.setText("Search all dates");
            noResultsFix = () -> {
                dateField.setText("");
                doSearch();
            };

        } else {
            noResultsTitle.setText("No buses found for this route");
            noResultsHint.setText("Try different cities, or clear From and To.");
            noResultsAction.setText("Show all buses");
            noResultsFix = () -> {
                fromField.setText("");
                toField.setText("");
                doSearch();
            };
        }

        tableLayout.show(tableHolder, "none");
    }

    private void loadDateRange() {
        String sql = "SELECT MIN(travel_date), MAX(travel_date) FROM buses";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                java.sql.Date first = rs.getDate(1);
                java.sql.Date last = rs.getDate(2);
                if (first != null) {
                    firstDate = first.toLocalDate();
                }
                if (last != null) {
                    lastDate = last.toLocalDate();
                }
            }

        } catch (SQLException ex) {
            System.err.println("Could not load date range: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Search buses
    // ------------------------------------------------------------------
    private void searchBuses() {

        StringBuilder sql = new StringBuilder(
                "SELECT id, bus_name, source, destination, " +
                        "travel_date, departure_time, price, available_seats, " +
                        (hasBusType ? "bus_type" : "'Standard'") + " AS bus_type, " +
                        (hasBusType ? "features" : "''") + " AS features " +
                        "FROM buses WHERE source LIKE ? AND destination LIKE ?");

        String date = dateField.getText().trim();

        if (!date.isEmpty()) {
            LocalDate parsed = parseDate(date);
            if (parsed == null) {
                JOptionPane.showMessageDialog(this,
                        "Please enter the date as dd/MM/yyyy (for example 07/11/2026).");
                return;
            }
            date = parsed.toString();
            sql.append(" AND travel_date = ?");
        }

        sql.append(" ORDER BY travel_date, departure_time");

        busModel.setRowCount(0);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sql.toString())) {

            ps.setString(1, "%" + fromField.getText().trim() + "%");
            ps.setString(2, "%" + toField.getText().trim() + "%");

            if (!date.isEmpty()) {
                ps.setString(3, date);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    busModel.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getString("bus_name"),
                            rs.getString("source"),
                            rs.getString("destination"),
                            rs.getDate("travel_date"),
                            rs.getString("departure_time"),
                            rs.getDouble("price"),
                            rs.getInt("available_seats"),
                            rs.getString("bus_type"),
                            rs.getString("features")
                    });
                }
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this, "Failed to search buses: " + ex.getMessage());
        }

        updatePriceRange();
    }

    // ------------------------------------------------------------------
    // Book a ticket
    // ------------------------------------------------------------------
    private void bookTicket() {

        int row = busTable.getSelectedRow();

        if (row == -1) {
            JOptionPane.showMessageDialog(
                    this, "Please select a bus first.");
            return;
        }

        row = busTable.convertRowIndexToModel(row);

        int busId = ((Number) busModel.getValueAt(row, 0)).intValue();
        double price = ((Number) busModel.getValueAt(row, 6)).doubleValue();
        int seats = ((Number) seatSpinner.getValue()).intValue();

        if (seats <= 0) {
            JOptionPane.showMessageDialog(
                    this, "Number of seats must be greater than zero.");
            return;
        }

        double total = price * seats;

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Book " + seats + " seat(s)?\nTotal price: " + money(total),
                "Confirm Booking",
                JOptionPane.YES_NO_OPTION);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                String updateSql =
                        "UPDATE buses SET available_seats = " +
                                "available_seats - ? " +
                                "WHERE id = ? AND available_seats >= ?";

                try (PreparedStatement update =
                             conn.prepareStatement(updateSql)) {

                    update.setInt(1, seats);
                    update.setInt(2, busId);
                    update.setInt(3, seats);

                    if (update.executeUpdate() == 0) {
                        conn.rollback();
                        JOptionPane.showMessageDialog(
                                this, "Not enough seats available.");
                        return;
                    }
                }

                String insertSql =
                        "INSERT INTO bookings " +
                                "(user_id, bus_id, seats, total_price) " +
                                "VALUES (?, ?, ?, ?)";

                try (PreparedStatement insert =
                             conn.prepareStatement(insertSql)) {

                    insert.setInt(1, userId);
                    insert.setInt(2, busId);
                    insert.setInt(3, seats);
                    insert.setDouble(4, total);

                    insert.executeUpdate();
                }

                conn.commit();

                JOptionPane.showMessageDialog(
                        this, "Ticket booked successfully!");

                searchBuses();

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this, "Failed to book ticket: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Load the logged-in user's tickets (bus, flight, train, hotel)
    // ------------------------------------------------------------------
    private void loadMyBookings() {

        bookingModel.setRowCount(0);

        String busSql =
                "SELECT b.id, bs.bus_name, bs.source, bs.destination, " +
                        "bs.travel_date, bs.departure_time, b.seats, " +
                        "b.total_price, b.status " +
                        "FROM bookings b " +
                        "JOIN buses bs ON b.bus_id = bs.id " +
                        "WHERE b.user_id = ? ORDER BY b.id DESC";

        String travelSql =
                "SELECT id, kind, title, route_info, travel_date, " +
                        "travel_time, quantity, total_price, status " +
                        "FROM travel_bookings " +
                        "WHERE user_id = ? ORDER BY id DESC";

        try (Connection conn = DatabaseConnection.getConnection()) {

            try (PreparedStatement ps = conn.prepareStatement(busSql)) {
                ps.setInt(1, userId);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        bookingModel.addRow(new Object[]{
                                "BUS-" + rs.getInt("id"),
                                "Bus",
                                rs.getString("bus_name"),
                                rs.getString("source") + " - " +
                                        rs.getString("destination"),
                                rs.getDate("travel_date"),
                                rs.getString("departure_time"),
                                rs.getInt("seats"),
                                rs.getDouble("total_price"),
                                rs.getString("status")
                        });
                    }
                }
            }

            if (hasTravel) {
                try (PreparedStatement ps = conn.prepareStatement(travelSql)) {
                    ps.setInt(1, userId);

                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String kind = rs.getString("kind");
                            String prefix = kind.equals("FLIGHT") ? "FLT"
                                    : kind.equals("TRAIN") ? "TRN" : "HTL";
                            String label = kind.equals("FLIGHT") ? "Flight"
                                    : kind.equals("TRAIN") ? "Train" : "Hotel";

                            bookingModel.addRow(new Object[]{
                                    prefix + "-" + rs.getInt("id"),
                                    label,
                                    rs.getString("title"),
                                    rs.getString("route_info"),
                                    rs.getDate("travel_date"),
                                    rs.getString("travel_time"),
                                    rs.getInt("quantity"),
                                    rs.getDouble("total_price"),
                                    rs.getString("status")
                            });
                        }
                    }
                }
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this, "Failed to load tickets: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Cancel a ticket and return the seats
    // ------------------------------------------------------------------
    private void cancelTicket() {

        int row = bookingTable.getSelectedRow();

        if (row == -1) {
            JOptionPane.showMessageDialog(
                    this, "Please select the ticket you want to cancel.");
            return;
        }

        row = bookingTable.convertRowIndexToModel(row);

        String ref = String.valueOf(bookingModel.getValueAt(row, 0));
        int bookingId = Integer.parseInt(ref.substring(ref.indexOf('-') + 1));

        String status =
                String.valueOf(bookingModel.getValueAt(row, 8));

        if (!"BOOKED".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(
                    this, "This ticket is already cancelled or inactive.");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to cancel this ticket?",
                "Confirm Cancellation",
                JOptionPane.YES_NO_OPTION);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        if (!ref.startsWith("BUS-")) {
            cancelTravelBooking(bookingId);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                int busId;
                int seats;

                String selectSql =
                        "SELECT bus_id, seats FROM bookings " +
                                "WHERE id = ? AND user_id = ? AND status = 'BOOKED'";

                try (PreparedStatement select =
                             conn.prepareStatement(selectSql)) {

                    select.setInt(1, bookingId);
                    select.setInt(2, userId);

                    try (ResultSet rs = select.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(
                                    this, "Ticket not found or already cancelled.");
                            return;
                        }

                        busId = rs.getInt("bus_id");
                        seats = rs.getInt("seats");
                    }
                }

                String cancelSql =
                        "UPDATE bookings SET status = 'CANCELLED' " +
                                "WHERE id = ? AND user_id = ? AND status = 'BOOKED'";

                try (PreparedStatement updateBooking =
                             conn.prepareStatement(cancelSql)) {

                    updateBooking.setInt(1, bookingId);
                    updateBooking.setInt(2, userId);

                    if (updateBooking.executeUpdate() == 0) {
                        conn.rollback();
                        JOptionPane.showMessageDialog(
                                this, "Failed to cancel the ticket.");
                        return;
                    }
                }

                String returnSeatsSql =
                        "UPDATE buses SET available_seats = " +
                                "available_seats + ? WHERE id = ?";

                try (PreparedStatement updateBus =
                             conn.prepareStatement(returnSeatsSql)) {

                    updateBus.setInt(1, seats);
                    updateBus.setInt(2, busId);
                    updateBus.executeUpdate();
                }

                conn.commit();

                JOptionPane.showMessageDialog(
                        this, "Ticket cancelled successfully.");

                loadMyBookings();
                searchBuses();

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this, "Failed to cancel ticket: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Hero image loader
    // ------------------------------------------------------------------
    private static Image loadHeroImage() {

        URL imageURL = DashboardFrame.class.getResource("/bus-station.png");

        if (imageURL != null) {
            return new ImageIcon(imageURL).getImage();
        }

        File[] locations = {
                new File("bus-station.png"),
                new File("src/bus-station.png"),
                new File("images/bus-station.png")
        };

        for (File file : locations) {
            if (file.isFile()) {
                return new ImageIcon(file.getAbsolutePath()).getImage();
            }
        }

        System.err.println("bus-station.png not found. Check the image location.");
        return null;
    }

    // ==================================================================
    // Flights, trains and hotels (same look as the bus search)
    // ==================================================================
    private class TravelView {

        private final String kind;      // FLIGHT, TRAIN or HOTEL
        private final String table;
        private final boolean stay;     // true for hotels
        private final String noun;      // flights, trains or hotels

        private final DefaultTableModel model;
        private final JTable view;
        private final TableRowSorter<DefaultTableModel> sorter;

        private final JLabel heading = new JLabel();
        private final RangeSlider slider = new RangeSlider();
        private final JLabel minLabel = new JLabel("\u20B90");
        private final JLabel maxLabel = new JLabel("\u20B90");

        private final String[] classNames;
        private final FilterChip[] classChips;
        private final FilterChip[] timeChips;

        private final JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
        private final JSpinner nights = new JSpinner(new SpinnerNumberModel(1, 1, 30, 1));

        private final CardLayout cards = new CardLayout();
        private final JPanel holder = new JPanel(cards);
        private final JLabel emptyTitle = new JLabel("Nothing found");
        private final JLabel emptyHint = new JLabel(" ");
        private final RoundButton emptyAction = new RoundButton(
                "Search again", Theme.PRIMARY, Theme.PRIMARY_DARK, Color.WHITE);
        private Runnable emptyFix;
        private boolean searched;

        TravelView(String kind) {
            this.kind = kind;
            this.stay = kind.equals("HOTEL");
            this.table = kind.equals("FLIGHT") ? "flights"
                    : kind.equals("TRAIN") ? "trains" : "hotels";
            this.noun = table;

            String[] columns;
            if (stay) {
                columns = new String[]{"ID", "Hotel", "City", "Room Type",
                        "Rating", "Price / Night", "Rooms Left"};
                classNames = new String[]{"3+ Rating", "4+ Rating"};
            } else if (kind.equals("FLIGHT")) {
                columns = new String[]{"ID", "Airline", "Flight", "From", "To",
                        "Date", "Departs", "Arrives", "Class", "Price", "Seats Left"};
                classNames = new String[]{"Economy", "Premium", "Business"};
            } else {
                columns = new String[]{"ID", "Train", "Train No.", "From", "To",
                        "Date", "Departs", "Arrives", "Class", "Price", "Seats Left"};
                classNames = new String[]{"Sleeper", "AC 3 Tier", "AC 2 Tier", "AC First"};
            }

            model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            view = new JTable(model);
            styleTable(view);
            view.setPreferredScrollableViewportSize(new Dimension(700, 480));

            sorter = new TableRowSorter<>(model);
            Comparator<Object> numeric =
                    Comparator.comparingDouble((Object o) -> ((Number) o).doubleValue());
            int[] numericColumns = stay ? new int[]{0, 4, 5, 6} : new int[]{0, 9, 10};
            for (int column : numericColumns) {
                sorter.setComparator(column, numeric);
            }
            view.setRowSorter(sorter);

            classChips = new FilterChip[classNames.length];
            for (int i = 0; i < classNames.length; i++) {
                classChips[i] = new FilterChip(classNames[i], null, 13);
            }

            timeChips = stay ? new FilterChip[0] : new FilterChip[]{
                    new FilterChip("Before 10 AM", new SimpleIcon(SimpleIcon.SUNRISE, 26), 14),
                    new FilterChip("10 AM - 5 PM", new SimpleIcon(SimpleIcon.SUN, 26), 14),
                    new FilterChip("5 PM - 11 PM", new SimpleIcon(SimpleIcon.SUNSET, 26), 14),
                    new FilterChip("After 11 PM", new SimpleIcon(SimpleIcon.MOON, 26), 14)
            };
        }

        JComponent build() {
            RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10), 16);
            card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

            heading.setFont(Theme.HEADING);
            heading.setForeground(Theme.TEXT);
            heading.setText("Available " + noun);

            slider.setOnChange(this::applyFilters);
            for (FilterChip chip : classChips) {
                chip.addActionListener(e -> applyFilters());
            }
            for (FilterChip chip : timeChips) {
                chip.addActionListener(e -> applyFilters());
            }

            holder.setOpaque(false);
            holder.add(wrapTable(view), "table");
            holder.add(buildEmpty(), "none");
            emptyAction.addActionListener(e -> {
                if (emptyFix != null) {
                    emptyFix.run();
                }
            });

            JPanel middle = new JPanel(new BorderLayout(16, 0));
            middle.setOpaque(false);
            middle.add(buildFilters(), BorderLayout.WEST);
            middle.add(holder, BorderLayout.CENTER);

            // Booking bar: seats (or rooms and nights) + book button
            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            left.setOpaque(false);

            JLabel qtyLabel = new JLabel(stay ? "Rooms:" : "Seats:");
            qtyLabel.setFont(Theme.BODY_BOLD);
            qtyLabel.setForeground(Theme.TEXT);
            qty.setFont(Theme.BODY);
            left.add(qtyLabel);
            left.add(qty);

            if (stay) {
                JLabel nightsLabel = new JLabel("Nights:");
                nightsLabel.setFont(Theme.BODY_BOLD);
                nightsLabel.setForeground(Theme.TEXT);
                nights.setFont(Theme.BODY);
                left.add(Box.createHorizontalStrut(12));
                left.add(nightsLabel);
                left.add(nights);
            }

            String buttonText = stay ? "Book Hotel"
                    : kind.equals("FLIGHT") ? "Book Flight" : "Book Train";
            RoundButton bookButton = new RoundButton(
                    buttonText, Theme.PRIMARY, Theme.PRIMARY_DARK, Color.WHITE);
            bookButton.addActionListener(e -> book());

            JPanel bar = new JPanel(new BorderLayout());
            bar.setOpaque(false);
            bar.add(left, BorderLayout.WEST);
            bar.add(bookButton, BorderLayout.EAST);

            card.add(heading, BorderLayout.NORTH);
            card.add(middle, BorderLayout.CENTER);
            card.add(bar, BorderLayout.SOUTH);
            return card;
        }

        private JComponent buildFilters() {
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setOpaque(false);
            panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14));

            GridBagConstraints g = new GridBagConstraints();
            g.gridx = 0;
            g.weightx = 1;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.anchor = GridBagConstraints.NORTH;

            JLabel title = new JLabel("Filters");
            title.setFont(new Font("Segoe UI", Font.PLAIN, 22));
            title.setForeground(FILTER_GRAY);

            JButton clearAll = new JButton("Clear All");
            clearAll.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            clearAll.setForeground(new Color(0xA4, 0xA8, 0xAD));
            clearAll.setOpaque(false);
            clearAll.setContentAreaFilled(false);
            clearAll.setBorderPainted(false);
            clearAll.setFocusPainted(false);
            clearAll.setCursor(new Cursor(Cursor.HAND_CURSOR));
            clearAll.addActionListener(e -> clearFilters());

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.add(title, BorderLayout.WEST);
            header.add(clearAll, BorderLayout.EAST);

            g.gridy = 0;
            g.insets = new Insets(0, 0, 10, 0);
            panel.add(header, g);

            JSeparator line = new JSeparator();
            line.setForeground(new Color(0xE6, 0xE6, 0xE6));
            g.gridy = 1;
            g.insets = new Insets(0, 0, 10, 0);
            panel.add(line, g);

            // Class (flights, trains) or rating (hotels)
            g.gridy = 2;
            g.insets = new Insets(10, 0, 12, 0);
            panel.add(sectionLabel(stay ? "Rating" : "Class"), g);

            int columns = classNames.length == 3 ? 3 : 2;
            int rows = (classNames.length + columns - 1) / columns;
            JPanel classGrid = new JPanel(new GridLayout(rows, columns, 8, 8));
            classGrid.setOpaque(false);
            for (FilterChip chip : classChips) {
                classGrid.add(chip);
            }
            g.gridy = 3;
            g.insets = new Insets(0, 0, 26, 0);
            panel.add(classGrid, g);

            // Price range
            g.gridy = 4;
            g.insets = new Insets(0, 0, 14, 0);
            panel.add(sectionLabel("Price Range"), g);

            g.gridy = 5;
            g.insets = new Insets(0, 0, 0, 0);
            panel.add(slider, g);

            minLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            minLabel.setForeground(Theme.TEXT);
            maxLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            maxLabel.setForeground(Theme.TEXT);
            maxLabel.setHorizontalAlignment(SwingConstants.RIGHT);

            JPanel priceLabels = new JPanel(new GridLayout(1, 2));
            priceLabels.setOpaque(false);
            priceLabels.add(minLabel);
            priceLabels.add(maxLabel);

            g.gridy = 6;
            g.insets = new Insets(0, 4, 0, 4);
            panel.add(priceLabels, g);

            // Departure time (flights and trains only)
            if (!stay) {
                g.gridy = 7;
                g.insets = new Insets(26, 0, 12, 0);
                panel.add(sectionLabel("Departure Time"), g);

                JPanel timeGrid = new JPanel(new GridLayout(2, 2, 10, 10));
                timeGrid.setOpaque(false);
                for (FilterChip chip : timeChips) {
                    timeGrid.add(chip);
                }
                g.gridy = 8;
                g.insets = new Insets(0, 0, 10, 0);
                panel.add(timeGrid, g);
            }

            g.gridy = 9;
            g.weighty = 1;
            g.fill = GridBagConstraints.BOTH;
            g.insets = new Insets(0, 0, 0, 0);
            panel.add(Box.createVerticalGlue(), g);

            return panel;
        }

        private JPanel buildEmpty() {
            JPanel p = new JPanel(new GridBagLayout());
            p.setBackground(Color.WHITE);
            p.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

            emptyTitle.setFont(Theme.HEADING);
            emptyTitle.setForeground(Theme.TEXT);
            emptyHint.setFont(Theme.BODY);
            emptyHint.setForeground(Theme.TEXT_MUTED);

            GridBagConstraints g = new GridBagConstraints();
            g.gridx = 0;

            int iconKind = kind.equals("FLIGHT") ? SimpleIcon.AIRPLANE
                    : kind.equals("TRAIN") ? SimpleIcon.TRAIN : SimpleIcon.HOTEL;
            g.gridy = 0;
            g.insets = new Insets(0, 0, 12, 0);
            p.add(new JLabel(new SimpleIcon(iconKind, 56, true)), g);

            g.gridy = 1;
            g.insets = new Insets(0, 0, 4, 0);
            p.add(emptyTitle, g);

            g.gridy = 2;
            g.insets = new Insets(0, 0, 16, 0);
            p.add(emptyHint, g);

            g.gridy = 3;
            g.insets = new Insets(0, 0, 0, 0);
            p.add(emptyAction, g);

            return p;
        }

        // Reads the search bar and loads matching rows
        void search() {
            String dateText = dateField.getText().trim();
            LocalDate date = null;

            if (!dateText.isEmpty()) {
                date = parseDate(dateText);
                if (date == null) {
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Please enter the date as dd/MM/yyyy (for example 07/11/2026).");
                    return;
                }
            }

            searched = true;

            String from = "%" + fromField.getText().trim() + "%";
            String to = "%" + toField.getText().trim() + "%";

            String sql;
            if (stay) {
                sql = "SELECT id, hotel_name, city, room_type, rating, " +
                        "price_per_night, rooms_available FROM hotels " +
                        "WHERE city LIKE ? AND hotel_name LIKE ? " +
                        "ORDER BY rating DESC, price_per_night";
            } else {
                sql = "SELECT id, carrier, code, source, destination, travel_date, " +
                        "departure_time, arrival_time, travel_class, price, " +
                        "available_seats FROM " + table +
                        " WHERE source LIKE ? AND destination LIKE ?" +
                        (date != null ? " AND travel_date = ?" : "") +
                        " ORDER BY travel_date, departure_time";
            }

            model.setRowCount(0);

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, from);
                ps.setString(2, to);
                if (!stay && date != null) {
                    ps.setString(3, date.toString());
                }

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        if (stay) {
                            model.addRow(new Object[]{
                                    rs.getInt("id"),
                                    rs.getString("hotel_name"),
                                    rs.getString("city"),
                                    rs.getString("room_type"),
                                    rs.getFloat("rating"),
                                    rs.getDouble("price_per_night"),
                                    rs.getInt("rooms_available")
                            });
                        } else {
                            model.addRow(new Object[]{
                                    rs.getInt("id"),
                                    rs.getString("carrier"),
                                    rs.getString("code"),
                                    rs.getString("source"),
                                    rs.getString("destination"),
                                    rs.getDate("travel_date"),
                                    rs.getString("departure_time"),
                                    rs.getString("arrival_time"),
                                    rs.getString("travel_class"),
                                    rs.getDouble("price"),
                                    rs.getInt("available_seats")
                            });
                        }
                    }
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(DashboardFrame.this,
                        "Failed to search " + noun + ": " + ex.getMessage());
            }

            fitPriceRange();
        }

        void reload() {
            if (searched) {
                search();
            }
        }

        private void fitPriceRange() {
            int priceColumn = stay ? 5 : 9;
            int low = 0;
            int high = 0;
            boolean any = false;

            for (int i = 0; i < model.getRowCount(); i++) {
                double price = ((Number) model.getValueAt(i, priceColumn)).doubleValue();
                int floor = (int) Math.floor(price);
                int ceil = (int) Math.ceil(price);
                if (!any) {
                    low = floor;
                    high = ceil;
                    any = true;
                } else {
                    low = Math.min(low, floor);
                    high = Math.max(high, ceil);
                }
            }

            slider.setRange(low, high);
            applyFilters();
        }

        void clearFilters() {
            for (FilterChip chip : classChips) {
                chip.setSelected(false);
            }
            for (FilterChip chip : timeChips) {
                chip.setSelected(false);
            }
            slider.reset();
            applyFilters();
        }

        private void applyFilters() {
            final int low = slider.getLow();
            final int high = slider.getHigh();
            final int priceColumn = stay ? 5 : 9;

            final boolean[] classOn = new boolean[classChips.length];
            boolean anyClass = false;
            for (int i = 0; i < classChips.length; i++) {
                classOn[i] = classChips[i].isSelected();
                anyClass = anyClass || classOn[i];
            }
            final boolean useClass = anyClass;

            final boolean[] timeOn = new boolean[timeChips.length];
            boolean anyTime = false;
            for (int i = 0; i < timeChips.length; i++) {
                timeOn[i] = timeChips[i].isSelected();
                anyTime = anyTime || timeOn[i];
            }
            final boolean useTime = anyTime;

            minLabel.setText("\u20B9" + low);
            maxLabel.setText("\u20B9" + high);

            sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
                @Override
                public boolean include(
                        Entry<? extends DefaultTableModel, ? extends Integer> entry) {

                    double price = ((Number) entry.getValue(priceColumn)).doubleValue();
                    if (price < low || price > high) {
                        return false;
                    }

                    if (stay) {
                        double rating = ((Number) entry.getValue(4)).doubleValue();
                        if (classOn[1] && rating < 4.0) {
                            return false;
                        }
                        return !(classOn[0] && rating < 3.0);
                    }

                    if (useClass) {
                        String travelClass = String.valueOf(entry.getValue(8));
                        boolean match = false;
                        for (int i = 0; i < classNames.length; i++) {
                            if (classOn[i] && classNames[i].equals(travelClass)) {
                                match = true;
                            }
                        }
                        if (!match) {
                            return false;
                        }
                    }

                    if (useTime) {
                        int bucket = timeBucket(String.valueOf(entry.getValue(6)));
                        return bucket >= 0 && timeOn[bucket];
                    }
                    return true;
                }
            });

            heading.setText("Available " + noun + " (" + view.getRowCount() + ")");
            updateEmpty();
        }

        private void updateEmpty() {
            if (view.getRowCount() > 0) {
                cards.show(holder, "table");
                return;
            }

            if (model.getRowCount() > 0) {
                emptyTitle.setText("No " + noun + " match your filters");
                emptyHint.setText("Try removing a filter or widening the price range.");
                emptyAction.setText("Clear filters");
                emptyFix = this::clearFilters;

            } else if (stay) {
                emptyTitle.setText("No hotels found");
                emptyHint.setText("Try another city, or clear the hotel name.");
                emptyAction.setText("Show all hotels");
                emptyFix = () -> {
                    fromField.setText("");
                    toField.setText("");
                    search();
                };

            } else if (!dateField.getText().trim().isEmpty()) {
                emptyTitle.setText("No " + noun + " found for this date");
                emptyHint.setText("Try another date, or search all dates.");
                emptyAction.setText("Search all dates");
                emptyFix = () -> {
                    dateField.setText("");
                    search();
                };

            } else {
                emptyTitle.setText("No " + noun + " found for this route");
                emptyHint.setText("Try different cities, or clear From and To.");
                emptyAction.setText("Show all " + noun);
                emptyFix = () -> {
                    fromField.setText("");
                    toField.setText("");
                    search();
                };
            }

            cards.show(holder, "none");
        }

        // Book the selected flight, train or hotel
        void book() {
            int row = view.getSelectedRow();

            if (row == -1) {
                JOptionPane.showMessageDialog(DashboardFrame.this,
                        "Please select a " + (stay ? "hotel"
                                : kind.equals("FLIGHT") ? "flight" : "train")
                                + " first.");
                return;
            }

            row = view.convertRowIndexToModel(row);

            int itemId = ((Number) model.getValueAt(row, 0)).intValue();
            int count = ((Number) qty.getValue()).intValue();
            int nightCount = stay ? ((Number) nights.getValue()).intValue() : 1;
            double unitPrice =
                    ((Number) model.getValueAt(row, stay ? 5 : 9)).doubleValue();
            double total = unitPrice * count * nightCount;

            String title;
            String route;
            String time = "-";
            java.sql.Date travelDate;

            if (stay) {
                String dateText = dateField.getText().trim();
                LocalDate checkIn = dateText.isEmpty()
                        ? LocalDate.now() : parseDate(dateText);
                if (checkIn == null) {
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Please enter the check-in date as dd/MM/yyyy.");
                    return;
                }

                title = String.valueOf(model.getValueAt(row, 1));
                route = model.getValueAt(row, 2) + " (" + nightCount + " night"
                        + (nightCount > 1 ? "s" : "") + ")";
                travelDate = java.sql.Date.valueOf(checkIn);
            } else {
                title = model.getValueAt(row, 1) + " " + model.getValueAt(row, 2);
                route = model.getValueAt(row, 3) + " - " + model.getValueAt(row, 4);
                travelDate = java.sql.Date.valueOf(
                        String.valueOf(model.getValueAt(row, 5)));
                time = String.valueOf(model.getValueAt(row, 6));
            }

            String question = stay
                    ? "Book " + count + " room(s) for " + nightCount
                    + " night(s) at " + title + "?\nTotal price: " + money(total)
                    : "Book " + count + " seat(s) on " + title + "?\n" + route
                    + "\nTotal price: " + money(total);

            int confirmation = JOptionPane.showConfirmDialog(
                    DashboardFrame.this, question,
                    "Confirm Booking", JOptionPane.YES_NO_OPTION);

            if (confirmation != JOptionPane.YES_OPTION) {
                return;
            }

            String column = stay ? "rooms_available" : "available_seats";

            try (Connection conn = DatabaseConnection.getConnection()) {

                conn.setAutoCommit(false);

                try {
                    String updateSql = "UPDATE " + table + " SET " + column + " = "
                            + column + " - ? WHERE id = ? AND " + column + " >= ?";

                    try (PreparedStatement update = conn.prepareStatement(updateSql)) {
                        update.setInt(1, count);
                        update.setInt(2, itemId);
                        update.setInt(3, count);

                        if (update.executeUpdate() == 0) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(DashboardFrame.this,
                                    stay ? "Not enough rooms available."
                                            : "Not enough seats available.");
                            return;
                        }
                    }

                    String insertSql =
                            "INSERT INTO travel_bookings (user_id, kind, item_id, " +
                                    "title, route_info, travel_date, travel_time, " +
                                    "quantity, nights, total_price) " +
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

                    try (PreparedStatement insert = conn.prepareStatement(insertSql)) {
                        insert.setInt(1, userId);
                        insert.setString(2, kind);
                        insert.setInt(3, itemId);
                        insert.setString(4, title);
                        insert.setString(5, route);
                        insert.setDate(6, travelDate);
                        insert.setString(7, time);
                        insert.setInt(8, count);
                        insert.setInt(9, nightCount);
                        insert.setDouble(10, total);
                        insert.executeUpdate();
                    }

                    conn.commit();

                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            stay ? "Hotel booked successfully!"
                                    : "Ticket booked successfully!");

                    search();

                } catch (SQLException ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(DashboardFrame.this,
                        "Failed to book: " + ex.getMessage());
            }
        }
    }

    // ==================================================================
    // Custom UI components (no other files needed)
    // ==================================================================

    // Red banner with the bus station photo behind a red gradient
    private static class HeroPanel extends JPanel {

        private final Image image;

        HeroPanel(Image image) {
            this.image = image;
            setOpaque(true);
            setBackground(Theme.PRIMARY_DARK);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();

            if (image != null) {
                int iw = image.getWidth(null);
                int ih = image.getHeight(null);
                if (iw > 0 && ih > 0) {
                    double scale = Math.max((double) w / iw, (double) h / ih);
                    int dw = (int) (iw * scale);
                    int dh = (int) (ih * scale);
                    g2.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, this);
                }
            }

            // Lapisan merah tipis: foto tetap terlihat jelas, tulisan putih tetap terbaca
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(184, 58, 65, 95),
                    0, h, new Color(90, 20, 25, 150)));
            g2.fillRect(0, 0, w, h);
            g2.dispose();
        }
    }

    // White rounded card with a soft shadow
    private static class RoundedPanel extends JPanel {

        private final int arc;

        RoundedPanel(LayoutManager layout, int arc) {
            super(layout);
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(0, 0, 0, 28));
            g2.fillRoundRect(0, 3, getWidth(), getHeight() - 3, arc, arc);

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight() - 3, arc, arc);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Rounded chip with an icon above the label (filters panel)
    private static class FilterChip extends JToggleButton {

        FilterChip(String text, Icon icon, int fontSize) {
            super(text, icon);
            setFont(new Font("Segoe UI", Font.PLAIN, fontSize));
            setVerticalTextPosition(SwingConstants.BOTTOM);
            setHorizontalTextPosition(SwingConstants.CENTER);
            setIconTextGap(6);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(12, 4, 12, 4));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            boolean on = isSelected();
            g2.setColor(on ? Theme.PRIMARY_LIGHT : Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(on ? Theme.PRIMARY : new Color(0xD5, 0xD9, 0xDD));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();

            setForeground(on ? Theme.PRIMARY_DARK : FILTER_GRAY);
            super.paintComponent(g);
        }
    }

    // Slider with two handles (min and max price)
    private static class RangeSlider extends JComponent {

        private static final int PAD = 11;

        private int min = 0;
        private int max = 1;
        private int low = 0;
        private int high = 1;
        private int active = 0; // 1 = low handle, 2 = high handle
        private Runnable onChange;

        RangeSlider() {
            setPreferredSize(new Dimension(220, 32));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    int lowX = toX(low);
                    int highX = toX(high);
                    if (lowX == highX) {
                        active = e.getX() < lowX ? 1 : 2;
                    } else {
                        active = Math.abs(e.getX() - lowX)
                                <= Math.abs(e.getX() - highX) ? 1 : 2;
                    }
                    move(e.getX());
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    move(e.getX());
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    active = 0;
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        void setOnChange(Runnable onChange) {
            this.onChange = onChange;
        }

        void setRange(int min, int max) {
            this.min = min;
            this.max = Math.max(max, min + 1);
            this.low = this.min;
            this.high = this.max;
            repaint();
        }

        void reset() {
            low = min;
            high = max;
            repaint();
        }

        int getLow() {
            return low;
        }

        int getHigh() {
            return high;
        }

        private int toX(int value) {
            double span = getWidth() - 2.0 * PAD;
            return PAD + (int) Math.round(span * (value - min) / (max - min));
        }

        private int toValue(int x) {
            double span = getWidth() - 2.0 * PAD;
            double ratio = span <= 0 ? 0 : (x - PAD) / span;
            ratio = Math.max(0, Math.min(1, ratio));
            return min + (int) Math.round(ratio * (max - min));
        }

        private void move(int x) {
            int value = toValue(x);
            if (active == 1) {
                low = Math.min(value, high);
            } else if (active == 2) {
                high = Math.max(value, low);
            }
            repaint();
            if (onChange != null) {
                onChange.run();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int cy = getHeight() / 2;
            int lowX = toX(low);
            int highX = toX(high);

            g2.setColor(new Color(0xE0, 0xE0, 0xE0));
            g2.fillRoundRect(PAD, cy - 2, getWidth() - 2 * PAD, 4, 4, 4);

            g2.setColor(Theme.PRIMARY);
            g2.fillRect(lowX, cy - 2, Math.max(0, highX - lowX), 4);

            g2.setStroke(new BasicStroke(2f));
            for (int x : new int[]{lowX, highX}) {
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 9, cy - 9, 18, 18);
                g2.setColor(Theme.PRIMARY);
                g2.drawOval(x - 9, cy - 9, 18, 18);
            }
            g2.dispose();
        }
    }

    // Text field that shows a gray hint while empty
    private static class PlaceholderField extends JTextField {

        private String hint;

        void setHint(String hint) {
            this.hint = hint;
            repaint();
        }

        PlaceholderField(String hint) {
            super(10);
            this.hint = hint;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(0x9A, 0x9A, 0x9A));
                g2.setFont(getFont());
                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(hint, in.left, y);
                g2.dispose();
            }
        }
    }

    // Small drawn icons (no image files needed)
    private static class SimpleIcon implements Icon {

        static final int ARROW = 0;
        static final int PIN = 1;
        static final int CALENDAR = 2;
        static final int BUS = 3;
        static final int SNOW = 4;
        static final int NOSNOW = 5;
        static final int BED = 6;
        static final int SEAT = 7;
        static final int TRACK = 8;
        static final int TOILET = 9;
        static final int OFFER = 10;
        static final int BUS_LINE = 11;
        static final int SUNRISE = 12;
        static final int SUN = 13;
        static final int SUNSET = 14;
        static final int MOON = 15;
        static final int AIRPLANE = 16;
        static final int TRAIN = 17;
        static final int HOTEL = 18;
        static final int SWAP = 19;

        private static final Color ICON_LINE = new Color(0x5F, 0x65, 0x6B);

        private final int kind;
        private final int size;
        private final boolean badge;

        SimpleIcon(int kind, int size) {
            this(kind, size, false);
        }

        // badge = true draws the icon in red on a light red circle (mode tabs)
        SimpleIcon(int kind, int size, boolean badge) {
            this.kind = kind;
            this.size = size;
            this.badge = badge;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        private static void drawSnow(Graphics2D g2) {
            for (int a = 0; a < 3; a++) {
                AffineTransform old = g2.getTransform();
                g2.rotate(Math.toRadians(a * 60), 11, 11);
                g2.drawLine(11, 2, 11, 20);
                g2.drawLine(8, 4, 11, 7);
                g2.drawLine(14, 4, 11, 7);
                g2.drawLine(8, 18, 11, 15);
                g2.drawLine(14, 18, 11, 15);
                g2.setTransform(old);
            }
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);

            double scale = size / 22.0;
            if (badge) {
                g2.setColor(Theme.PRIMARY_LIGHT);
                g2.fillOval(0, 0, size, size);
                g2.translate(size * 0.2, size * 0.2);
                scale = (size * 0.6) / 22.0;
            }
            g2.scale(scale, scale);
            g2.setStroke(new BasicStroke(1.6f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(ICON_LINE);

            switch (kind) {
                case ARROW:
                    g2.setColor(ICON_DARK);
                    g2.fillPolygon(
                            new int[]{11, 19, 11, 3},
                            new int[]{2, 19, 14, 19}, 4);
                    break;

                case PIN:
                    g2.setColor(ICON_DARK);
                    g2.fillOval(4, 1, 14, 14);
                    g2.fillPolygon(
                            new int[]{5, 17, 11},
                            new int[]{11, 11, 21}, 3);
                    g2.setColor(SEG_BG);
                    g2.fillOval(8, 5, 6, 6);
                    break;

                case CALENDAR:
                    g2.setColor(ICON_DARK);
                    g2.fillRoundRect(2, 4, 18, 16, 4, 4);
                    g2.setColor(SEG_BG);
                    g2.fillRect(4, 10, 14, 8);
                    g2.setColor(ICON_DARK);
                    g2.fillRect(6, 1, 2, 5);
                    g2.fillRect(14, 1, 2, 5);
                    break;

                case BUS:
                    g2.setColor(Theme.PRIMARY);
                    g2.fillRoundRect(1, 2, 20, 16, 6, 6);
                    g2.setColor(Color.WHITE);
                    g2.fillRect(4, 5, 14, 6);
                    g2.setColor(Theme.PRIMARY_DARK);
                    g2.fillOval(4, 15, 5, 5);
                    g2.fillOval(13, 15, 5, 5);
                    break;

                case SNOW:
                    drawSnow(g2);
                    break;

                case NOSNOW:
                    drawSnow(g2);
                    g2.drawLine(3, 3, 19, 19);
                    break;

                case BED:
                    g2.drawLine(2, 5, 2, 18);
                    g2.drawLine(2, 15, 20, 15);
                    g2.drawLine(20, 15, 20, 18);
                    g2.drawRoundRect(4, 9, 5, 4, 2, 2);
                    g2.drawRect(10, 10, 10, 5);
                    break;

                case SEAT:
                    g2.drawLine(7, 3, 9, 12);
                    g2.drawLine(9, 12, 17, 12);
                    g2.drawLine(17, 12, 17, 19);
                    g2.drawLine(9, 12, 9, 19);
                    g2.drawLine(11, 8, 14, 8);
                    break;

                case TRACK:
                    g2.drawOval(5, 2, 12, 12);
                    g2.drawOval(9, 6, 4, 4);
                    g2.drawLine(5, 18, 17, 18);
                    break;

                case TOILET:
                    g2.drawOval(3, 2, 5, 5);
                    g2.drawOval(14, 2, 5, 5);
                    g2.drawRoundRect(2, 9, 7, 10, 3, 3);
                    g2.drawRoundRect(13, 9, 7, 10, 3, 3);
                    break;

                case OFFER:
                    g2.drawPolygon(
                            new int[]{11, 16, 18, 15, 11, 7, 4, 6, 9},
                            new int[]{1, 7, 13, 18, 20, 18, 13, 8, 6}, 9);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                    g2.drawString("%", 7, 17);
                    break;

                case BUS_LINE:
                    g2.drawRoundRect(3, 2, 16, 16, 6, 6);
                    g2.drawLine(3, 11, 19, 11);
                    g2.drawLine(7, 6, 15, 6);
                    g2.drawOval(5, 18, 3, 3);
                    g2.drawOval(14, 18, 3, 3);
                    break;

                case SUNRISE:
                    g2.drawArc(6, 8, 10, 10, 0, 180);
                    g2.drawLine(2, 18, 20, 18);
                    g2.drawLine(11, 2, 11, 5);
                    g2.drawLine(3, 9, 5, 11);
                    g2.drawLine(19, 9, 17, 11);
                    g2.drawLine(7, 21, 15, 21);
                    break;

                case SUN:
                    g2.drawOval(7, 7, 8, 8);
                    for (int a = 0; a < 8; a++) {
                        AffineTransform old = g2.getTransform();
                        g2.rotate(Math.toRadians(a * 45), 11, 11);
                        g2.drawLine(11, 1, 11, 4);
                        g2.setTransform(old);
                    }
                    break;

                case SUNSET:
                    g2.drawArc(6, 10, 10, 10, 0, 180);
                    g2.drawLine(2, 17, 20, 17);
                    g2.drawLine(11, 4, 11, 7);
                    g2.drawLine(3, 9, 5, 11);
                    g2.drawLine(19, 9, 17, 11);
                    g2.drawLine(7, 20, 15, 20);
                    break;

                case MOON: {
                    Area crescent = new Area(new Ellipse2D.Double(4, 3, 14, 14));
                    crescent.subtract(new Area(new Ellipse2D.Double(8, 1, 14, 14)));
                    g2.fill(crescent);
                    break;
                }

                case AIRPLANE:
                    g2.setColor(Theme.PRIMARY);
                    g2.fillRoundRect(2, 9, 18, 4, 4, 4);
                    g2.fillPolygon(new int[]{8, 13, 10, 8},
                            new int[]{9, 9, 1, 1}, 4);
                    g2.fillPolygon(new int[]{8, 13, 10, 8},
                            new int[]{13, 13, 21, 21}, 4);
                    g2.fillPolygon(new int[]{2, 6, 4, 2},
                            new int[]{9, 9, 4, 4}, 4);
                    break;

                case TRAIN:
                    g2.setColor(Theme.PRIMARY);
                    g2.fillRoundRect(4, 2, 14, 17, 5, 5);
                    g2.setColor(Color.WHITE);
                    g2.fillRect(6, 5, 10, 5);
                    g2.fillOval(7, 13, 3, 3);
                    g2.fillOval(12, 13, 3, 3);
                    g2.setColor(Theme.PRIMARY_DARK);
                    g2.fillRect(5, 19, 3, 3);
                    g2.fillRect(14, 19, 3, 3);
                    break;

                case SWAP:
                    g2.setColor(ICON_DARK);
                    g2.drawLine(3, 7, 19, 7);
                    g2.drawLine(15, 3, 19, 7);
                    g2.drawLine(15, 11, 19, 7);
                    g2.drawLine(19, 15, 3, 15);
                    g2.drawLine(7, 11, 3, 15);
                    g2.drawLine(7, 19, 3, 15);
                    break;

                default: // HOTEL
                    g2.setColor(Theme.PRIMARY);
                    g2.fillRect(4, 2, 10, 19);
                    g2.fillRect(14, 8, 5, 13);
                    g2.setColor(Color.WHITE);
                    g2.fillRect(6, 5, 2, 2);
                    g2.fillRect(10, 5, 2, 2);
                    g2.fillRect(6, 10, 2, 2);
                    g2.fillRect(10, 10, 2, 2);
                    g2.fillRect(6, 15, 2, 2);
                    g2.fillRect(10, 15, 2, 2);
                    g2.fillRect(16, 11, 2, 2);
                    g2.fillRect(16, 15, 2, 2);
                    break;
            }
            g2.dispose();
        }
    }

    // Pill-shaped button with hover color
    private static class RoundButton extends JButton {

        private final Color base;
        private final Color hover;
        private boolean over;
        private int arc = -1;
        private Color outline;

        RoundButton(String text, Color base, Color hover, Color foreground) {
            super(text);
            this.base = base;
            this.hover = hover;

            setForeground(foreground);
            setFont(Theme.BUTTON);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    over = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    over = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(over ? hover : base);
            int a = arc >= 0 ? arc : getHeight();
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), a, a);
            if (outline != null) {
                g2.setColor(outline);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, a, a);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        void setArc(int arc) {
            this.arc = arc;
            repaint();
        }

        void setOutline(Color outline) {
            this.outline = outline;
            repaint();
        }
    }

    // Striped rows, rupee formatting, colored status text
    private static class StripedRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            Object shown = value;
            if (value instanceof Double) {
                shown = money((Double) value);
            }

            super.getTableCellRendererComponent(
                    table, shown, isSelected, false, row, column);

            setFont(Theme.BODY);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setOpaque(true);
            setForeground(Theme.TEXT);

            if (isSelected) {
                setBackground(Theme.SELECTION);
            } else {
                setBackground(row % 2 == 0 ? Color.WHITE : Theme.ROW_ALT);
            }

            if ("BOOKED".equals(value)) {
                setForeground(Theme.SUCCESS);
                setFont(Theme.BODY_BOLD);
            } else if ("CANCELLED".equals(value)) {
                setForeground(Theme.ERROR);
                setFont(Theme.BODY_BOLD);
            }

            return this;
        }
    }
}