package org.iudigital.emergencies;

import org.iudigital.emergencies.service.EmergencyManagementSystem;
import ui.SistemaEmergenciasUI;
import ui.EmergencyController;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        System.out.println(" Iniciando Sistema de Gestión de Emergencias Médicas...");

        // Crear el sistema de emergencias
        EmergencyManagementSystem system = new EmergencyManagementSystem();

        // Iniciar el sistema en un hilo separado
        Thread systemThread = new Thread(() -> {
            system.start();
        });
        systemThread.setDaemon(true);
        systemThread.start();

        // Iniciar la interfaz gráfica
        SwingUtilities.invokeLater(() -> {
            crearYMostrarGUI(system);
        });
    }

    private static void crearYMostrarGUI(EmergencyManagementSystem system) {
        try {

            SistemaEmergenciasUI ui = new SistemaEmergenciasUI();


            EmergencyController controller = new EmergencyController(system, ui);


            JFrame frame = new JFrame("Sistema de Gestión de Emergencias");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1200, 800);
            frame.setLocationRelativeTo(null);


            frame.add(ui.getPanelPrincipal());


            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                    System.out.println("Cerrando aplicación...");
                    controller.stop();

                }
            });


            frame.setVisible(true);

            System.out.println(" Interfaz gráfica iniciada correctamente");

        } catch (Exception e) {
            System.err.println(" Error al iniciar la interfaz gráfica: " + e.getMessage());
            e.printStackTrace();
        }
    }
}