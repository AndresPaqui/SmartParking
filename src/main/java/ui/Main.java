package main.java.ui;

import main.java.data.DatosIniciales;
import main.java.model.ConfiguracionSistema;
import main.java.model.EstadoPago;
import main.java.model.Pago;
import main.java.model.RegistroSalida;
import main.java.model.ResultadoSalida;
import main.java.model.Ticket;
import main.java.service.ControlSalida;
import main.java.service.ProcesadorPagos;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;

import java.awt.BorderLayout;
import java.awt.Font;

public class Main {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private JPanel principal;
    private JPanel panelSalida;
    private JTextField txtCampoIdentificador;
    private JButton btnValidar;
    private JTable tblTickets;
    private JTable tblSalidas;
    private JTextField txtIdManual;
    private JTextField txtOperador;
    private JTextField txtMotivo;
    private JButton btnSalidaManual;
    private JTextField txtCampoQr;
    private JButton btnSolicitarPago;
    private JButton btnProcesarSiguiente;
    private JTable tblCola;
    private JTable tblHistorialPagos;
    private JLabel lblLongitudCola;
    private JLabel lblEsperaPromedio;
    private JPanel panelPagos;
    private JTabbedPane tbnPane1;

    private ControlSalida controlSalida;
    private DefaultTableModel modeloTickets;
    private DefaultTableModel modeloSalidas;

    // [M3 · 100% mío] lógica y modelos de pagos
    private ProcesadorPagos procesadorPagos;
    private DefaultTableModel modeloCola;
    private DefaultTableModel modeloHistorialPagos;

    public Main() {
        ConfiguracionSistema configuracion = DatosIniciales.cargarConfiguracion();
        List<Ticket> tickets = DatosIniciales.cargarTicketsIniciales();

        controlSalida = new ControlSalida(tickets, configuracion);
        procesadorPagos = new ProcesadorPagos(tickets, configuracion);
        modeloTickets = crearModeloNoEditable("ID", "Placa", "Código QR", "Ingreso", "Estado", "Monto");
        modeloSalidas = crearModeloNoEditable("Ticket", "Hora", "Tipo", "Operador", "Motivo");
        tblTickets.setModel(modeloTickets);
        tblSalidas.setModel(modeloSalidas);
        modeloCola = crearModeloNoEditable("ID Pago", "Ticket", "Monto", "Intentos", "Solicitud");
        modeloHistorialPagos = crearModeloNoEditable("ID Pago", "Ticket", "Monto", "Estado", "Intentos");
        tblCola.setModel(modeloCola);
        tblHistorialPagos.setModel(modeloHistorialPagos);
        // Tema visual

        Tema.estilizarCampo(txtCampoIdentificador);
        Tema.estilizarCampo(txtIdManual);
        Tema.estilizarCampo(txtOperador);
        Tema.estilizarCampo(txtMotivo);
        Tema.estilizarCampo(txtCampoQr);
        Tema.estilizarEtiqueta(lblLongitudCola);
        Tema.estilizarEtiqueta(lblEsperaPromedio);
        Tema.estilizarTabla(tblTickets);
        Tema.estilizarTabla(tblSalidas);
        Tema.estilizarTabla(tblCola);
        Tema.estilizarTabla(tblHistorialPagos);
        Tema.aplicarFondoRecursivo(principal);

        btnValidar.addActionListener(evento -> {
            try {
                ResultadoSalida resultado = controlSalida.validarSalida(txtCampoIdentificador.getText());
                switch (resultado) {
                    case AUTORIZADA:
                        Ticket ticket = controlSalida.buscarTicketActivo(txtCampoIdentificador.getText());
                        if (ticket == null) {
                            throw new IllegalStateException("El ticket ya no está activo.");
                        }
                        RegistroSalida registro = controlSalida.autorizarSalida(ticket);
                        JOptionPane.showMessageDialog(principal,
                                "Salida autorizada para el ticket " + registro.getIdTicket() + ".",
                                "Salida autorizada", JOptionPane.INFORMATION_MESSAGE);
                        break;
                    case TICKET_NO_ENCONTRADO:
                        mostrarError(principal, "No se encontró un ticket activo con ese código QR o placa.");
                        break;
                    case NO_PAGADO:
                        mostrarError(principal, "El ticket no está pagado. Debe completar el pago antes de salir.");
                        break;
                    case GRACIA_VENCIDA:
                        mostrarError(principal,
                                "Venció el tiempo de gracia. Se aplicó el recargo y se requiere un nuevo pago.");
                        break;
                    default:
                        throw new IllegalStateException("Resultado de salida no reconocido.");
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                mostrarError(principal, ex.getMessage());
            } finally {
                actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
            }
        });

        btnSalidaManual.addActionListener(evento -> {
            try {
                RegistroSalida registro = controlSalida.autorizarSalidaManual(
                        txtIdManual.getText(), txtOperador.getText(), txtMotivo.getText());
                JOptionPane.showMessageDialog(principal,
                        "Salida manual registrada para el ticket " + registro.getIdTicket() + ".",
                        "Salida manual", JOptionPane.INFORMATION_MESSAGE);
                txtIdManual.setText("");
                txtOperador.setText("");
                txtMotivo.setText("");
            } catch (IllegalArgumentException | IllegalStateException ex) {
                mostrarError(principal, ex.getMessage());
            } finally {
                actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
            }
        });

        btnSolicitarPago.addActionListener(evento -> {
            try {
                Pago pago = procesadorPagos.solicitarPago(txtCampoQr.getText());
                JOptionPane.showMessageDialog(principal,
                        "Pago " + pago.getIdPago() + " en cola por $" + String.format("%.2f", pago.getMonto()) + ".",
                        "Pago solicitado", JOptionPane.INFORMATION_MESSAGE);
                txtCampoQr.setText("");
            } catch (IllegalArgumentException | IllegalStateException ex) {
                mostrarError(principal, ex.getMessage());
            } finally {
                actualizarTablasPagos();
            }
        });

        btnProcesarSiguiente.addActionListener(evento -> {
            Pago pago = procesadorPagos.procesarSiguiente();
            if (pago == null) {
                JOptionPane.showMessageDialog(principal, "La cola de pagos está vacía.",
                        "Cola vacía", JOptionPane.WARNING_MESSAGE);
            } else if (pago.getEstado() == EstadoPago.APROBADO) {
                JOptionPane.showMessageDialog(principal,
                        "Pago " + pago.getIdPago() + " aprobado. Ticket " + pago.getTicket().getId() + " pagado.",
                        "Pago aprobado", JOptionPane.INFORMATION_MESSAGE);
            } else if (procesadorPagos.getColaPendiente().contains(pago)) {
                mostrarError(principal, "Pago " + pago.getIdPago() + " falló (" + pago.getEstado()
                        + "). Se reencoló, intento " + pago.getIntentos()
                        + " de " + procesadorPagos.getMaxIntentos() + ".");
            } else {
                mostrarError(principal, "Pago " + pago.getIdPago()
                        + " falló definitivamente (" + pago.getEstado() + ").");
            }
            actualizarTablasPagos();
        });
        tbnPane1.addChangeListener(evento -> {
            actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
            actualizarTablasPagos();
        });


        actualizarTablas(controlSalida, modeloTickets, modeloSalidas);
        actualizarTablasPagos();   // [M3 · 100% mío]
    }

    private void actualizarTablasPagos() {
        modeloCola.setRowCount(0);
        for (Pago pago : procesadorPagos.getColaPendiente()) {
            modeloCola.addRow(new Object[]{
                    pago.getIdPago(),
                    pago.getTicket().getId(),
                    String.format("$%.2f", pago.getMonto()),
                    pago.getIntentos(),
                    pago.getHoraSolicitud().format(FORMATO_FECHA)
            });
        }

        modeloHistorialPagos.setRowCount(0);
        for (Pago pago : procesadorPagos.getHistorialPagos()) {
            modeloHistorialPagos.addRow(new Object[]{
                    pago.getIdPago(),
                    pago.getTicket().getId(),
                    String.format("$%.2f", pago.getMonto()),
                    pago.getEstado(),
                    pago.getIntentos()
            });
        }

        lblLongitudCola.setText("Pagos en cola: " + procesadorPagos.getLongitudCola());
        lblEsperaPromedio.setText(String.format("Espera promedio: %.0f s",
                procesadorPagos.calcularEsperaPromedio()));
    }

    private static DefaultTableModel crearModeloNoEditable(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Main ventanaPrincipal = new Main();
            JFrame ventana = new JFrame("Smart Parking");
            ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JLabel titulo = new JLabel("Smart Parking");
            titulo.setFont(new Font("Arial", Font.BOLD, 18));
            titulo.setForeground(Tema.TEXTO);
            titulo.setBorder(BorderFactory.createEmptyBorder(14, 18, 4, 18));

            JLabel subtitulo = new JLabel("Control de salidas y pagos QR");
            subtitulo.setFont(new Font("Arial", Font.PLAIN, 12));
            subtitulo.setForeground(Tema.TEXTO_SUAVE);
            subtitulo.setBorder(BorderFactory.createEmptyBorder(0, 18, 10, 18));

            JPanel encabezado = new JPanel(new BorderLayout());
            encabezado.add(titulo, BorderLayout.NORTH);
            encabezado.add(subtitulo, BorderLayout.SOUTH);
            Tema.aplicarFondo(encabezado);

            JPanel raiz = new JPanel(new BorderLayout());
            raiz.add(encabezado, BorderLayout.NORTH);
            raiz.add(ventanaPrincipal.principal, BorderLayout.CENTER);
            Tema.aplicarFondo(raiz);
            ventana.setContentPane(raiz);
            ventana.setMinimumSize(new Dimension(1000, 650));
            ventana.pack();
            ventana.setLocationRelativeTo(null);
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

    private void createUIComponents() {
        panelSalida = new PanelTarjeta();
        panelPagos = new PanelTarjeta();
        btnValidar = new BotonRedondeado("VALIDAR SALIDA");
        btnSalidaManual = new BotonRedondeado("REGISTRAR SALIDA MANUAL");
        btnSolicitarPago = new BotonRedondeado("SOLICITAR PAGO");
        btnProcesarSiguiente = new BotonRedondeado("PROCESAR SIGUIENTE");
    }


}
