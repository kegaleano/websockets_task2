package com.example;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.net.URI;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import javax.swing.text.StyledDocument;
import javax.websocket.ClientEndpoint;
import javax.websocket.CloseReason;
import javax.websocket.ContainerProvider;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.WebSocketContainer;

@ClientEndpoint
public class ClienteWS {
    private JFrame ventana;
    private JButton btnProcesar;
    private JProgressBar barraProgreso;
    private JLabel etiquetaEstado;
    private JLabel indicadorConexion;
    private JTextPane areaResultados;
    private JSpinner spinnerN;
    private StyledDocument docResultados;
    private volatile Session sesion;
    private Style estiloPrimo;
    private Style estiloNoPrimo;
    private Style estiloInfo;
    private Style estiloSeparador;

    public ClienteWS() {
    }

    @OnOpen
    public void onOpen(Session sesion) {
        this.sesion = sesion;
        System.out.println("[Cliente] Conectado al servidor.");
        SwingUtilities.invokeLater(() -> {
            this.btnProcesar.setEnabled(true);
            this.etiquetaEstado.setText("Conectado al servidor.");
            this.indicadorConexion.setForeground(new Color(0, 160, 0));
            this.indicadorConexion.setText("● Conectado");
        });
    }

    @OnMessage
    public void onMessage(String mensaje) {
        System.out.println("[Cliente] JSON recibido: " + mensaje);
        SwingUtilities.invokeLater(() -> this.procesarMensajeJSON(mensaje));
    }

    @OnClose
    public void onClose(Session sesion, CloseReason razon) {
        System.out.println("[Cliente] Conexión cerrada: " + razon.getReasonPhrase());
        SwingUtilities.invokeLater(() -> {
            this.etiquetaEstado.setText("Desconectado.");
            this.indicadorConexion.setForeground(Color.RED);
            this.indicadorConexion.setText("● Desconectado");
            this.btnProcesar.setEnabled(false);
        });
    }

    @OnError
    public void onError(Throwable error) {
        System.err.println("[Cliente] Error WebSocket: " + error.getMessage());
        SwingUtilities.invokeLater(() -> {
            this.etiquetaEstado.setText("Error: " + error.getMessage());
            this.btnProcesar.setEnabled(true);
        });
    }

    private void procesarMensajeJSON(String json) {
        if (json.contains("\"status\"")) {
            this.manejarMensajeFinal(json);
        } else if (json.contains("\"error\"")) {
            this.manejarMensajeError(json);
        } else if (json.contains("\"info\"")) {
            this.manejarMensajeInfo(json);
        } else if (json.contains("\"processed\"")) {
            this.manejarMensajeProgreso(json);
        }

    }

    private void manejarMensajeProgreso(String json) {
        int procesados = this.extraerEntero(json, "processed");
        int total = this.extraerEntero(json, "total");
        String result = this.extraerCadena(json, "result");
        if (total > 0) {
            int pct = (int)((double)procesados / (double)total * (double)100.0F);
            this.barraProgreso.setValue(pct);
            this.barraProgreso.setString(pct + "%");
        }

        this.etiquetaEstado.setText("Procesando: " + procesados + " de " + total);
        boolean esPrimo = result.contains("es primo") && !result.contains("no es primo");
        this.agregarTexto("[" + procesados + "/" + total + "] " + result + "\n", esPrimo ? this.estiloPrimo : this.estiloNoPrimo);
    }

    private void manejarMensajeFinal(String json) {
        int total = this.extraerEntero(json, "total");
        this.barraProgreso.setValue(100);
        this.barraProgreso.setString("100%");
        this.etiquetaEstado.setText("Completado: " + total + " números evaluados.");
        this.agregarTexto("──────────────────────────────────\n", this.estiloSeparador);
        this.agregarTexto("✔ Proceso finalizado exitosamente.\n", this.estiloInfo);
        this.btnProcesar.setEnabled(true);
    }

    private void manejarMensajeError(String json) {
        String error = this.extraerCadena(json, "error");
        this.etiquetaEstado.setText("Error del servidor: " + error);
        this.agregarTexto("[ERROR] " + error + "\n", this.estiloNoPrimo);
        this.btnProcesar.setEnabled(true);
    }

    private void manejarMensajeInfo(String json) {
        String info = this.extraerCadena(json, "info");
        this.agregarTexto("[INFO] " + info + "\n", this.estiloInfo);
    }

    private void agregarTexto(String texto, Style estilo) {
        try {
            this.docResultados.insertString(this.docResultados.getLength(), texto, estilo);
            this.areaResultados.setCaretPosition(this.docResultados.getLength());
        } catch (BadLocationException e) {
            System.err.println("[Cliente] Error al escribir en área de resultados: " + e.getMessage());
        }

    }

    private int extraerEntero(String json, String clave) {
        String buscar = "\"" + clave + "\":";
        int idx = json.indexOf(buscar);
        if (idx == -1) {
            return 0;
        } else {
            int i;
            for(i = idx + buscar.length(); i < json.length() && json.charAt(i) == ' '; ++i) {
            }

            int j;
            for(j = i; j < json.length() && Character.isDigit(json.charAt(j)); ++j) {
            }

            try {
                return Integer.parseInt(json.substring(i, j));
            } catch (NumberFormatException var8) {
                return 0;
            }
        }
    }

    private String extraerCadena(String json, String clave) {
        String[] var6;
        for(String sep : var6 = new String[]{"\"" + clave + "\": \"", "\"" + clave + "\":\""}) {
            int idx = json.indexOf(sep);
            if (idx != -1) {
                int inicio = idx + sep.length();
                int fin = json.indexOf("\"", inicio);
                if (fin != -1) {
                    return json.substring(inicio, fin);
                }
            }
        }

        return "";
    }

    void buildUI() {
        this.ventana = new JFrame("WebSocket — Criba de Eratóstenes");
        this.ventana.setDefaultCloseOperation(3);
        this.ventana.setSize(560, 480);
        this.ventana.setLocationRelativeTo((Component)null);
        this.ventana.setResizable(false);
        JPanel panelPrincipal = new JPanel(new BorderLayout(8, 8));
        panelPrincipal.setBorder(new EmptyBorder(12, 12, 12, 12));
        this.ventana.setContentPane(panelPrincipal);
        JPanel panelTitulo = new JPanel(new BorderLayout());
        JLabel titulo = new JLabel("Criba de Eratóstenes vía WebSocket");
        titulo.setFont(titulo.getFont().deriveFont(1, 14.0F));
        panelTitulo.add(titulo, "West");
        this.indicadorConexion = new JLabel("● Conectando...");
        this.indicadorConexion.setForeground(Color.ORANGE);
        this.indicadorConexion.setFont(this.indicadorConexion.getFont().deriveFont(1));
        panelTitulo.add(this.indicadorConexion, "East");
        panelPrincipal.add(panelTitulo, "North");
        JPanel panelCentro = new JPanel(new BorderLayout(4, 8));
        JPanel panelControles = new JPanel(new FlowLayout(0, 8, 0));
        panelControles.add(new JLabel("Calcular primos del 2 al:"));
        SpinnerNumberModel modeloSpinner = new SpinnerNumberModel(30, 2, 1000, 5);
        this.spinnerN = new JSpinner(modeloSpinner);
        ((JSpinner.DefaultEditor)this.spinnerN.getEditor()).getTextField().setColumns(5);
        panelControles.add(this.spinnerN);
        this.btnProcesar = new JButton("▶ Procesar");
        this.btnProcesar.setEnabled(false);
        this.btnProcesar.addActionListener((e) -> this.iniciarProcesamiento());
        panelControles.add(this.btnProcesar);
        panelCentro.add(panelControles, "North");
        this.barraProgreso = new JProgressBar(0, 100);
        this.barraProgreso.setStringPainted(true);
        this.barraProgreso.setString("0%");
        this.barraProgreso.setPreferredSize(new Dimension(500, 22));
        panelCentro.add(this.barraProgreso, "Center");
        this.etiquetaEstado = new JLabel("Conectando al servidor...");
        this.etiquetaEstado.setFont(this.etiquetaEstado.getFont().deriveFont(2));
        panelCentro.add(this.etiquetaEstado, "South");
        this.areaResultados = new JTextPane();
        this.areaResultados.setEditable(false);
        this.areaResultados.setFont(new Font("Monospaced", 0, 12));
        this.areaResultados.setBackground(new Color(248, 248, 248));
        this.docResultados = this.areaResultados.getStyledDocument();
        this.inicializarEstilos();
        JScrollPane scroll = new JScrollPane(this.areaResultados);
        scroll.setPreferredSize(new Dimension(520, 280));
        scroll.setBorder(BorderFactory.createTitledBorder("Resultados parciales"));
        JPanel panelInferior = new JPanel(new BorderLayout());
        panelInferior.add(panelCentro, "North");
        panelInferior.add(scroll, "Center");
        panelPrincipal.add(panelInferior, "Center");
        this.ventana.setVisible(true);
    }

    private void inicializarEstilos() {
        StyleContext ctx = StyleContext.getDefaultStyleContext();
        this.estiloPrimo = this.areaResultados.addStyle("primo", (Style)null);
        StyleConstants.setForeground(this.estiloPrimo, new Color(0, 128, 0));
        StyleConstants.setBold(this.estiloPrimo, true);
        this.estiloNoPrimo = this.areaResultados.addStyle("noPrimo", (Style)null);
        StyleConstants.setForeground(this.estiloNoPrimo, new Color(100, 100, 100));
        this.estiloInfo = this.areaResultados.addStyle("info", (Style)null);
        StyleConstants.setForeground(this.estiloInfo, new Color(0, 80, 180));
        this.estiloSeparador = this.areaResultados.addStyle("sep", (Style)null);
        Object fgAttr = ctx.getStyle("default").getAttribute(StyleConstants.Foreground);
        StyleConstants.setForeground(this.estiloSeparador, fgAttr instanceof Color ? (Color)fgAttr : Color.DARK_GRAY);
    }

    private void iniciarProcesamiento() {
        int n = (Integer)this.spinnerN.getValue();
        this.barraProgreso.setValue(0);
        this.barraProgreso.setString("0%");

        try {
            this.docResultados.remove(0, this.docResultados.getLength());
        } catch (BadLocationException var3) {
        }

        this.etiquetaEstado.setText("Solicitando cálculo para N=" + n + "...");
        this.btnProcesar.setEnabled(false);

        try {
            if (this.sesion != null && this.sesion.isOpen()) {
                this.sesion.getBasicRemote().sendText("INICIAR:" + n);
                System.out.println("[Cliente] Comando enviado: INICIAR:" + n);
            } else {
                this.etiquetaEstado.setText("Error: no hay conexión activa con el servidor.");
                this.btnProcesar.setEnabled(true);
            }
        } catch (Exception e) {
            this.etiquetaEstado.setText("Error al enviar comando: " + e.getMessage());
            this.btnProcesar.setEnabled(true);
        }

    }

    public static void main(String[] args) throws Exception {
        ClienteWS cliente = new ClienteWS();
        SwingUtilities.invokeAndWait(cliente::buildUI);

        try {
            WebSocketContainer contenedor = ContainerProvider.getWebSocketContainer();
            contenedor.connectToServer(cliente, new URI("ws://localhost:8025/ws/primos"));
            System.out.println("[Cliente] Conectado al servidor WebSocket.");
        } catch (Exception e) {
            System.err.println("[Cliente] No se pudo conectar: " + e.getMessage());
            SwingUtilities.invokeLater(() -> {
                cliente.etiquetaEstado.setText("No se pudo conectar. ¿Está el servidor activo?");
                cliente.indicadorConexion.setForeground(Color.RED);
                cliente.indicadorConexion.setText("● Sin conexión");
                JOptionPane.showMessageDialog(cliente.ventana, "No se pudo conectar al servidor WebSocket.\nAsegúrate de que ServidorWS esté corriendo antes de iniciar el cliente.", "Error de conexión", 2);
            });
        }

    }
}

