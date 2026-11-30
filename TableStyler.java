package JAVA_PROJECT;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/**
 * Membuat JTable terlihat rapi:
 * header merah dan baris selang-seling.
 */
public class TableStyler {

    // ================= RUPIAH FORMAT =================

    public static String rupiah(double value) {

        DecimalFormatSymbols s = new DecimalFormatSymbols();

        s.setGroupingSeparator('.');

        return "Rp " + new DecimalFormat("#,##0", s).format(value);
    }


    // ================= TABLE STYLE =================

    public static void style(JTable table) {

        table.setRowHeight(34);
        table.setShowGrid(false);

        table.setIntercellSpacing(new Dimension(0, 0));

        table.setFont(Theme.BODY);

        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);

        table.setDefaultRenderer(
                Object.class,
                new StripedRenderer(false)
        );

        // TABLE HEADER
        JTableHeader header = table.getTableHeader();

        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 38));

        header.setDefaultRenderer(
                new DefaultTableCellRenderer() {

                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t,
                            Object value,
                            boolean isSelected,
                            boolean hasFocus,
                            int row,
                            int column) {

                        super.getTableCellRendererComponent(
                                t,
                                value,
                                false,
                                false,
                                row,
                                column
                        );

                        setBackground(Theme.RED);
                        setForeground(Color.WHITE);
                        setFont(Theme.BOLD);

                        setOpaque(true);

                        setBorder(
                                BorderFactory.createEmptyBorder(
                                        0, 10, 0, 10
                                )
                        );

                        return this;
                    }
                }
        );
    }


    // ================= MONEY COLUMN =================

    /**
     * Tampilkan kolom bernama columnName sebagai uang.
     * Contoh: Rp 150.000
     */
    public static void money(
            JTable table,
            String columnName) {

        table.getColumn(columnName).setCellRenderer(
                new StripedRenderer(true)
        );
    }


    // ================= SCROLL PANE =================

    public static JScrollPane scroll(JTable table) {

        JScrollPane sp = new JScrollPane(table);

        sp.setBorder(
                BorderFactory.createLineBorder(Theme.BORDER)
        );

        sp.getViewport().setBackground(Color.WHITE);

        return sp;
    }


    // ================= STRIPED RENDERER =================

    private static class StripedRenderer
            extends DefaultTableCellRenderer {

        private final boolean money;

        StripedRenderer(boolean money) {

            this.money = money;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {

            super.getTableCellRendererComponent(
                    table,
                    value,
                    isSelected,
                    false,
                    row,
                    column
            );

            // MONEY FORMAT
            if (money && value instanceof Number) {

                setText(
                        rupiah(((Number) value).doubleValue())
                );
            }

            setBorder(
                    BorderFactory.createEmptyBorder(
                            0, 10, 0, 10
                    )
            );

            setForeground(Theme.TEXT);

            // ROW COLORS
            if (isSelected) {

                setBackground(Theme.RED_LIGHT);

            } else {

                setBackground(
                        row % 2 == 0
                                ? Color.WHITE
                                : new Color(248, 249, 251)
                );
            }

            return this;
        }
    }
}
