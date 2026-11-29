package main.java.ui;

import main.java.data.DatosIniciales;
import main.java.model.ConfiguracionSistema;
import main.java.model.RegistroSalida;
import main.java.model.ResultadoSalida;
import main.java.model.Ticket;
import main.java.service.ControlSalida;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;

public class Main {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private JPanel principal;
    private JTabbedPane tabbedPane1;
    private JPanel panelSalida;
    private JTextField txtCampoIdentificador;
    private JButton btnValidar;
    private JTable tblTickets;
    private JTable tblSalidas;
    private JTextField txtIdManual;
    private JTextField txtoperador;
    private JTextField txtMotivo;
    private JButton btnSalidaManual;
    private JTextField txtCampoQr;
    private JButton btnSolicitarPago;
    private JButton btnProcesarSigueinte;
    private JTable tblCola;
    private JTable tblHistorialPagos;
    private JLabel lblLongitudCola;
    private JLabel lblEsperaPromedio;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ConfiguracionSistema configuracion = DatosIniciales.cargarConfiguracion();
            ControlSalida controlSalida =
                    new ControlSalida(DatosIniciales.cargarTicketsIniciales(), configuracion);

            DefaultTableModel modeloTickets = new DefaultTableModel(
                    new Object[]{"ID", "Placa", "Código QR", "Ingreso", "Estado", "Monto"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            DefaultTableModel modeloSalidas = new DefaultTableModel(
                    new Object[]{"Ticket", "Hora", "Tipo", "Operador", "Motivo"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            JTextField campoIdentificador = new JTextField(22);
            JTextField campoIdManual = new JTextField(10);
            JTextField campoOperador = new JTextField(10);
            JTextField campoMotivo = new JTextField(16);
            JTable tablaTickets = new JTable(modeloTickets);
            JTable tablaSalidas = new JTable(modeloSalidas);

            JPanel panel = new JPanel(new BorderLayout(8, 8));
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            JPanel panelValidacion = new JPanel(new FlowLayout(FlowLayout.LEFT));
            panelValidacion.add(new JLabel("Código QR o placa:"));
            panelValidacion.add(campoIdentificador);
            JButton botonValidar = new JButton("Validar y autorizar salida");
            botonValidar.addActionListener(evento -> {
                try {
                    ResultadoSalida resultado = controlSalida.validarSalida(campoIdentificador.getText());
                    switch (resultado) {
                        case AUTORIZADA:
                            Ticket ticket = controlSalida.buscarTicketActivo(campoIdentificador.getText());
                            if (ticket == null) {
                                throw new IllegalStateException("El ticket ya no está activo.");
                            }
                            RegistroSalida registro = controlSalida.autorizarSalida(ticket);
                            JOptionPane.showMessageDialog(panel,
                                    "Salida autorizada para el ticket " + registro.getIdTicket() + ".",
                                    "Salida autorizada", JOptionPane.INFORMATION_MESSAGE);
                            break;
                        case TICKET_NO_ENCONTRADO:
                            mostrarError(panel, "No se encontró un ticket activo con ese código QR o placa.");
                            break;
                        case NO_PAGADO:
                            mostrarError(panel, "El ticket no está pagado. Debe completar el pago antes de salir.");
                            break;
                        case GRACIA_VENCIDA:
                            mostrarError(panel,
                                    "Venció el tiempo de gracia. Se aplicó el recargo y se requiere un nuevo pago.");
                            break;
                        default:
                            throw new IllegalStateException("Resultado de salida no reconocido.");
                    }
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    mostrarError(panel, ex.getMessage());
                } finally {
                    actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
                }
            });
            panelValidacion.add(botonValidar);
            panel.add(panelValidacion, BorderLayout.NORTH);

            JPanel tablas = new JPanel(new GridLayout(2, 1, 0, 8));
            JScrollPane scrollTickets = new JScrollPane(tablaTickets);
            scrollTickets.setBorder(BorderFactory.createTitledBorder("Tickets activos"));
            JScrollPane scrollSalidas = new JScrollPane(tablaSalidas);
            scrollSalidas.setBorder(BorderFactory.createTitledBorder("Registro de salidas"));
            tablas.add(scrollTickets);
            tablas.add(scrollSalidas);
            panel.add(tablas, BorderLayout.CENTER);

            JPanel panelManual = new JPanel(new FlowLayout(FlowLayout.LEFT));
            panelManual.setBorder(BorderFactory.createTitledBorder("Cierre manual"));
            panelManual.add(new JLabel("ID ticket:"));
            panelManual.add(campoIdManual);
            panelManual.add(new JLabel("Operador:"));
            panelManual.add(campoOperador);
            panelManual.add(new JLabel("Motivo:"));
            panelManual.add(campoMotivo);
            JButton botonManual = new JButton("Registrar salida manual");
            botonManual.addActionListener(evento -> {
                try {
                    RegistroSalida registro = controlSalida.autorizarSalidaManual(
                            campoIdManual.getText(), campoOperador.getText(), campoMotivo.getText());
                    JOptionPane.showMessageDialog(panel,
                            "Salida manual registrada para el ticket " + registro.getIdTicket() + ".",
                            "Salida manual", JOptionPane.INFORMATION_MESSAGE);
                    campoIdManual.setText("");
                    campoOperador.setText("");
                    campoMotivo.setText("");
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    mostrarError(panel, ex.getMessage());
                } finally {
                    actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
                }
            });
            panelManual.add(botonManual);
            panel.add(panelManual, BorderLayout.SOUTH);

            JFrame ventana = new JFrame("Smart Parking - Control de salida");
            ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            ventana.setContentPane(panel);
            ventana.setMinimumSize(new Dimension(1000, 650));
            ventana.setLocationRelativeTo(null);
            actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
            ventana.setVisible(true);
        });
    }

    private static void actualizarTablas(ControlSalida controlSalida, DefaultTableModel modeloTickets,
                                        DefaultTableModel modeloSalidas) {
        modeloTickets.setRowCount(0);
        for (Ticket ticket : controlSalida.getTicketsActivos()) {
            modeloTickets.addRow(new Object[]{
                    ticket.getId(),
                    ticket.getPlaca(),
                    ticket.getCodigoQR(),
                    ticket.getHoraIngreso() == null ? "" : ticket.getHoraIngreso().format(FORMATO_FECHA),
                    ticket.getEstado(),
                    String.format("$%.2f", ticket.getMonto())
            });
        }

        modeloSalidas.setRowCount(0);
        for (RegistroSalida registro : controlSalida.getRegistroSalidas()) {
            modeloSalidas.addRow(new Object[]{
                    registro.getIdTicket(),
                    registro.getHora().format(FORMATO_FECHA),
                    registro.getTipo(),
                    registro.getOperador() == null ? "" : registro.getOperador(),
                    registro.getMotivo() == null ? "" : registro.getMotivo()
            });
        }
    }

    private static void mostrarError(JPanel panel, String mensaje) {
        JOptionPane.showMessageDialog(panel, mensaje,
                "No se pudo procesar la salida", JOptionPane.ERROR_MESSAGE);
    }
}
