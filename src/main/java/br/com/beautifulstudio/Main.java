package br.com.beautifulstudio;

import br.com.beautifulstudio.config.Database;
import br.com.beautifulstudio.controller.StudioController;
import br.com.beautifulstudio.dao.StudioDAO;
import br.com.beautifulstudio.service.StudioService;
import br.com.beautifulstudio.view.StudioView;
import br.com.beautifulstudio.view.Tema;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        try {
            Database.init();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Falha ao inicializar o banco.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                Tema.instalar();
                new StudioView(new StudioController(new StudioService(new StudioDAO()))).setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Falha ao abrir o sistema.");
            }
        });
    }
}
