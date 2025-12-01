package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class SistemaEmergenciasUI {
    private JPanel panelPrincipal;
    private JTable tablaEmergenciasProceso;
    private JTable tablaAmbulancias;
    private JTable tablaEmergenciasAtendidas;

    public SistemaEmergenciasUI() {
        initializeUI();
    }

    private void initializeUI() {
        panelPrincipal = new JPanel(new BorderLayout(10, 10));
        panelPrincipal.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Título principal
        JLabel tituloPrincipal = new JLabel("Sistema de Gestión de Emergencias", JLabel.CENTER);
        tituloPrincipal.setFont(new Font("Arial", Font.BOLD, 18));
        tituloPrincipal.setBorder(new EmptyBorder(0, 0, 15, 0));

        // Panel para el contenido principal
        JPanel panelContenido = new JPanel(new BorderLayout(0, 10));

        // Panel superior (Emergencias en proceso)
        JPanel panelSuperior = crearPanelEmergenciasProceso();

        // Panel para las otras dos tablas
        JPanel panelInferior = new JPanel(new GridLayout(2, 1, 10, 10));
        panelInferior.add(crearPanelAmbulancias());
        panelInferior.add(crearPanelEmergenciasAtendidas());

        // Ensamblar la interfaz
        panelContenido.add(panelSuperior, BorderLayout.NORTH);
        panelContenido.add(panelInferior, BorderLayout.CENTER);

        panelPrincipal.add(tituloPrincipal, BorderLayout.NORTH);
        panelPrincipal.add(panelContenido, BorderLayout.CENTER);
    }

    private JPanel crearPanelEmergenciasProceso() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(panelPrincipal.getWidth(), 150));

        // Modelo de tabla con columnas
        String[] columnas = {"ID", "Gravedad", "Ubicación", "Hora Recepción", "Estado"};
        DefaultTableModel model = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaEmergenciasProceso = new JTable(model);

        // Configuración básica de la tabla (sin colores especiales)
        tablaEmergenciasProceso.setFont(new Font("Arial", Font.PLAIN, 12));
        tablaEmergenciasProceso.setRowHeight(25);
        tablaEmergenciasProceso.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));

        JScrollPane scrollPane = new JScrollPane(tablaEmergenciasProceso);

        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                "Emergencias En Proceso"
        );
        border.setTitleFont(new Font("Arial", Font.BOLD, 12));
        panel.setBorder(border);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearPanelAmbulancias() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columnas = {"ID", "Tipo", "Estado"};
        DefaultTableModel model = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaAmbulancias = new JTable(model);

        // Configuración básica de la tabla
        tablaAmbulancias.setFont(new Font("Arial", Font.PLAIN, 12));
        tablaAmbulancias.setRowHeight(25);
        tablaAmbulancias.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));

        JScrollPane scrollPane = new JScrollPane(tablaAmbulancias);

        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                "Ambulancias"
        );
        border.setTitleFont(new Font("Arial", Font.BOLD, 12));
        panel.setBorder(border);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearPanelEmergenciasAtendidas() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columnas = {"ID", "Gravedad", "Ubicación", "Hora Resolución", "Tiempo Atención", "Estado"};
        DefaultTableModel model = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaEmergenciasAtendidas = new JTable(model);

        // Configuración básica de la tabla
        tablaEmergenciasAtendidas.setFont(new Font("Arial", Font.PLAIN, 11));
        tablaEmergenciasAtendidas.setRowHeight(22);
        tablaEmergenciasAtendidas.getTableHeader().setFont(new Font("Arial", Font.BOLD, 11));

        JScrollPane scrollPane = new JScrollPane(tablaEmergenciasAtendidas);

        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                "Emergencias Atendidas"
        );
        border.setTitleFont(new Font("Arial", Font.BOLD, 12));
        panel.setBorder(border);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    // Getters para las tablas (necesarios para el controlador)
    public JTable getTablaEmergenciasProceso() {
        return tablaEmergenciasProceso;
    }

    public JTable getTablaAmbulancias() {
        return tablaAmbulancias;
    }

    public JTable getTablaEmergenciasAtendidas() {
        return tablaEmergenciasAtendidas;
    }

    public JPanel getPanelPrincipal() {
        return panelPrincipal;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Sistema de Emergencias");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1000, 800);

            SistemaEmergenciasUI ui = new SistemaEmergenciasUI();
            frame.add(ui.getPanelPrincipal());

            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}