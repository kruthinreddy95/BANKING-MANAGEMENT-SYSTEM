package bank.ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * SOUND Banking — Centralized Swing UI Theme
 * Shared 1:1 Design Tokens with Web & Mobile Platforms
 */
public class Theme {

    // --- Neutral Palette ---
    public static final Color COLOR_BG = new Color(247, 247, 245);          // #F7F7F5
    public static final Color COLOR_SURFACE = new Color(255, 255, 255);     // #FFFFFF
    public static final Color COLOR_SURFACE_SUB = new Color(244, 244, 242); // #F4F4F2
    public static final Color COLOR_BORDER = new Color(232, 232, 228);      // #E8E8E4
    public static final Color COLOR_BORDER_FOCUS = new Color(17, 17, 16);   // #111110

    // --- Brand Ink ---
    public static final Color COLOR_BRAND = new Color(17, 17, 16);          // #111110
    public static final Color COLOR_BRAND_LIGHT = new Color(240, 240, 238); // #F0F0EE

    // --- Typography & Text ---
    public static final Color COLOR_TEXT_PRIMARY = new Color(17, 17, 16);   // #111110
    public static final Color COLOR_TEXT_SECONDARY = new Color(107, 107, 107);// #6B6B6B
    public static final Color COLOR_TEXT_MUTED = new Color(155, 155, 155);  // #9B9B9B
    public static final Color COLOR_TEXT_INVERSE = new Color(255, 255, 255);// #FFFFFF

    // --- Accent & Semantic ---
    public static final Color COLOR_ACCENT = new Color(24, 76, 120);        // Deep Slate Blue (Pleasant, not neon/purple)
    public static final Color COLOR_ACCENT_HOVER = new Color(17, 54, 86);
    public static final Color COLOR_ACCENT_SUBTLE = new Color(238, 243, 248);

    public static final Color COLOR_SUCCESS = new Color(34, 112, 69);
    public static final Color COLOR_SUCCESS_BG = new Color(239, 248, 242);
    public static final Color COLOR_SUCCESS_BORDER = new Color(193, 227, 206);

    public static final Color COLOR_WARNING = new Color(146, 96, 10);
    public static final Color COLOR_WARNING_BG = new Color(254, 247, 236);

    public static final Color COLOR_ERROR = new Color(185, 45, 30);
    public static final Color COLOR_ERROR_BG = new Color(253, 242, 240);
    public static final Color COLOR_ERROR_BORDER = new Color(243, 203, 198);

    // --- Typography Fonts ---
    public static final Font FONT_DISPLAY = new Font("SansSerif", Font.BOLD, 28);
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_HEADING = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font FONT_SMALL_BOLD = new Font("SansSerif", Font.BOLD, 11);
    public static final Font FONT_FINANCE = new Font("SansSerif", Font.BOLD, 24);
    public static final Font FONT_MONO = new Font("Monospaced", Font.BOLD, 13);

    // --- Component Styling Helpers ---

    public static void styleCard(JComponent c) {
        c.setBackground(COLOR_SURFACE);
        c.setBorder(new CompoundBorder(
            new LineBorder(COLOR_BORDER, 1),
            new EmptyBorder(16, 20, 16, 20)
        ));
    }

    public static void stylePrimaryButton(JButton btn) {
        btn.setFont(FONT_BODY_BOLD);
        btn.setBackground(COLOR_BRAND);
        btn.setForeground(COLOR_TEXT_INVERSE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(45, 45, 43));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(COLOR_BRAND);
            }
        });
    }

    public static void styleSecondaryButton(JButton btn) {
        btn.setFont(FONT_BODY);
        btn.setBackground(COLOR_SURFACE_SUB);
        btn.setForeground(COLOR_TEXT_PRIMARY);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(
            new LineBorder(COLOR_BORDER, 1),
            new EmptyBorder(8, 14, 8, 14)
        ));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(230, 230, 226));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(COLOR_SURFACE_SUB);
            }
        });
    }

    public static void styleInputField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setBackground(COLOR_SURFACE_SUB);
        field.setForeground(COLOR_TEXT_PRIMARY);
        field.setCaretColor(COLOR_TEXT_PRIMARY);
        field.setBorder(new CompoundBorder(
            new LineBorder(COLOR_BORDER, 1),
            new EmptyBorder(8, 10, 8, 10)
        ));
    }

    public static void styleTable(JTable table) {
        table.setBackground(COLOR_SURFACE);
        table.setForeground(COLOR_TEXT_PRIMARY);
        table.setFont(FONT_BODY);
        table.setRowHeight(36);
        table.setGridColor(COLOR_BORDER);
        table.setShowGrid(false);
        table.setShowHorizontalLines(true);
        table.setSelectionBackground(COLOR_ACCENT_SUBTLE);
        table.setSelectionForeground(COLOR_TEXT_PRIMARY);

        JTableHeader header = table.getTableHeader();
        header.setBackground(COLOR_SURFACE_SUB);
        header.setForeground(COLOR_TEXT_SECONDARY);
        header.setFont(FONT_SMALL_BOLD);
        header.setBorder(new MatteBorder(0, 0, 1, 0, COLOR_BORDER));
        header.setPreferredSize(new Dimension(header.getWidth(), 34));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
    }

    public static JPanel createStatusBadge(String text, boolean success) {
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        badge.setOpaque(true);
        badge.setBackground(success ? COLOR_SUCCESS_BG : COLOR_ERROR_BG);
        badge.setBorder(new LineBorder(success ? COLOR_SUCCESS_BORDER : COLOR_ERROR_BORDER, 1));
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL_BOLD);
        label.setForeground(success ? COLOR_SUCCESS : COLOR_ERROR);
        badge.add(label);
        return badge;
    }
}
