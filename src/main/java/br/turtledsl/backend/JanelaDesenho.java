package br.turtledsl.backend;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/** Janela Swing que exibe o desenho. A pintura fica em {@link PintorDesenho}. */
public final class JanelaDesenho {

    static final int LARGURA_INICIAL = 800;
    static final int ALTURA_INICIAL = 600;

    private JanelaDesenho() {
    }

    /** Abre a janela na thread de eventos e retorna em seguida. Exige ambiente gráfico. */
    public static void abrir(Desenho desenho) {
        SwingUtilities.invokeLater(() -> {
            var janela = new JFrame("TurtleDSL");
            // DISPOSE, e não EXIT: a JVM termina sozinha quando a última janela fecha.
            janela.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            janela.setContentPane(new Painel(desenho));
            janela.pack();
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }

    private static final class Painel extends JPanel {

        private static final long serialVersionUID = 1L;

        private final transient Desenho desenho;

        Painel(Desenho desenho) {
            this.desenho = desenho;
            setPreferredSize(new Dimension(LARGURA_INICIAL, ALTURA_INICIAL));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            // O Swing repinta ao redimensionar, e a escala é recalculada para o novo tamanho.
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                PintorDesenho.pintar(desenho, g2, getWidth(), getHeight());
            } finally {
                g2.dispose();
            }
        }
    }
}
