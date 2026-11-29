package main.java.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

public final class Tema {
    // Fondo general un poco más oscuro para que las tarjetas blancas resalten
    public static final Color FONDO = new Color(233, 238, 244);
    public static final Color TARJETA = new Color(255, 255, 255);
    public static final Color CAMPO = new Color(244, 247, 251);        // fondo de los campos de texto
    public static final Color NARANJA = new Color(91, 141, 184);       // acento azul suave
    public static final Color NARANJA_HOVER = new Color(74, 122, 163);
    public static final Color SELECCION = new Color(220, 234, 247);
    public static final Color TEXTO = new Color(45, 55, 72);
    public static final Color TEXTO_SUAVE = new Color(113, 128, 150);
    public static final Color LINEA = new Color(226, 232, 240);
    public static final Color BORDE_CAMPO = new Color(174, 187, 203); // borde de los campos
    public static final Color BORDE_FOCO = new Color(91, 141, 184);   // borde cuando el campo tiene el foco

    private Tema() {
    }

    public static void aplicarFondo(JComponent componente) {
        componente.setBackground(FONDO);
        componente.setOpaque(true);
    }

    public static void estilizarEtiqueta(JLabel etiqueta) {
        etiqueta.setForeground(TEXTO_SUAVE);
        etiqueta.setFont(new Font("Arial", Font.PLAIN, 13));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        etiqueta.setOpaque(false); // transparente: toma el color de la tarjeta
    }

    public static void estilizarCampo(JTextField campo) {
        campo.setBackground(CAMPO);
        campo.setForeground(TEXTO);
        campo.setCaretColor(TEXTO);
        campo.setSelectionColor(SELECCION);
        campo.setSelectedTextColor(TEXTO);
        campo.setFont(new Font("Arial", Font.PLAIN, 14));
        campo.setBorder(bordeCampo(BORDE_CAMPO));

        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                campo.setBorder(bordeCampo(BORDE_FOCO));
            }

            @Override
            public void focusLost(FocusEvent e) {
                campo.setBorder(bordeCampo(BORDE_CAMPO));
            }
        });
    }

    private static Border bordeCampo(Color color) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 1),
                new EmptyBorder(10, 12, 10, 12));
    }

    public static void estilizarTabla(JTable tabla) {
        tabla.setBackground(TARJETA);
        tabla.setForeground(TEXTO);
        tabla.setFont(new Font("Arial", Font.PLAIN, 13));
        tabla.setRowHeight(26);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setSelectionBackground(SELECCION);
        tabla.setSelectionForeground(TEXTO);
        tabla.setFillsViewportHeight(true);

        JTableHeader encabezado = tabla.getTableHeader();
        encabezado.setBackground(CAMPO);
        encabezado.setForeground(TEXTO_SUAVE);
        encabezado.setFont(new Font("Arial", Font.BOLD, 12));
        encabezado.setReorderingAllowed(false);
    }

    public static void estilizarScroll(JScrollPane scroll) {
        scroll.getViewport().setBackground(TARJETA);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE_CAMPO));
    }

    public static void aplicarFondoRecursivo(Container contenedor) {
        for (Component c : contenedor.getComponents()) {
            if (c instanceof PanelTarjeta) {
                // Las tarjetas se dibujan a sí mismas: no cambiamos su fondo
            } else if (c instanceof JPanel) {
                aplicarFondo((JPanel) c);
            } else if (c instanceof JLabel) {
                estilizarEtiqueta((JLabel) c);
            } else if (c instanceof JScrollPane) {
                estilizarScroll((JScrollPane) c);
            }
            if (c instanceof Container) {
                aplicarFondoRecursivo((Container) c);
            }
        }
    }
}