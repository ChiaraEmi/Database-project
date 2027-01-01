package soundwave.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;

import soundwave.data.Album;
import soundwave.data.Artist;
import soundwave.data.SongInput;

/**
 * Modal dialog for inserting a single song with optional collaborators.
 * The dialog collects all the data needed to build a {@link SongInput} instance
 * and returns it to the caller through a {@link Consumer} callback. It does not
 * perform any database access: persistence is delegated to the controller and
 * to the DAO layer.
 */
public final class SongDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String ERROR = "Errore";
    private static final int FIELD_COLUMNS = 20;
    private static final int INSET_GAP = 8;
    private static final int DIALOG_WIDTH = 550;
    private static final int DIALOG_HEIGHT = 550;
    private static final int COLLAB_LIST_HEIGHT = 80;
    private static final int COLLAB_LIST_WIDTH = 200;

    private final int mainArtistCode;
    private final int minSongs;
    private final int maxSongs;
    private final int pageCount;
    private final transient List<SongInput> slots;
    private final transient Map<Integer, Artist> artistByCode = new HashMap<>();
    private final transient Consumer<List<SongInput>> onConfirm;

    private final JTextField txtTitle = new JTextField(FIELD_COLUMNS);
    private final JTextField txtDuration = new JTextField(FIELD_COLUMNS);
    private final JTextField txtTrack = new JTextField(FIELD_COLUMNS);
    private final JTextField txtDesc = new JTextField(FIELD_COLUMNS);
    private final JTextField txtGenres = new JTextField(FIELD_COLUMNS);

    private final JComboBox<Artist> comboCollab = new JComboBox<>();
    private final JButton btnAddCollab = new JButton("+");
    private final JButton btnRemoveCollab = new JButton("-");
    private final DefaultListModel<Artist> collabModel = new DefaultListModel<>();
    private final JList<Artist> listCollabs = new JList<>(collabModel);

    private final JLabel lblCounter = new JLabel("Brano 1 di 1");
    private final JButton btnPrev = new JButton("< Indietro");
    private final JButton btnNext = new JButton("Avanti >");
    private final JButton btnOk = new JButton("Conferma Brani");
    private final JButton btnCancel = new JButton("Annulla");

    private int currentIndex;

    /**
     * Constructs the modal dialog for managing the album songs.
     *
     * @param parent the parent frame used to center the dialog.
     * @param albumType the selected album type ("Singolo", "EP" or "LP").
     * @param mainArtistCode the code of the album's main artist.
     * @param availableArtists the artists that can be selected as collaborators.
     * @param initialSongs the songs already added (may be null or empty).
     * @param onConfirm callback invoked with the final list when the user confirms.
     */
    public SongDialog(final JFrame parent, final String albumType, final int mainArtistCode,
                      final List<Artist> availableArtists, final List<SongInput> initialSongs,
                      final Consumer<List<SongInput>> onConfirm) {
        super(parent, buildTitle(albumType, mainArtistCode, availableArtists), true);
        this.mainArtistCode = mainArtistCode;
        this.onConfirm = Objects.requireNonNull(onConfirm, "onConfirm");

        final int[] lim = Album.limitsFor(albumType);
        this.minSongs = lim[0];
        this.maxSongs = lim[1];
        final int initialSize = initialSongs == null ? 0 : initialSongs.size();
        this.pageCount = Math.max(maxSongs, initialSize);

        if (availableArtists != null) {
            for (final Artist a : availableArtists) {
                artistByCode.put(a.getArtistCode(), a);
            }
        }

        this.slots = new ArrayList<>(pageCount);
        for (int i = 0; i < pageCount; i++) {
            if (initialSongs != null && i < initialSongs.size()) {
                this.slots.add(initialSongs.get(i));
            } else {
                this.slots.add(null);
            }
        }

        setLayout(new BorderLayout(10, 10));
        setSize(DIALOG_WIDTH, DIALOG_HEIGHT);
        setLocationRelativeTo(parent);

        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(INSET_GAP, INSET_GAP, INSET_GAP, INSET_GAP));
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(INSET_GAP, INSET_GAP, INSET_GAP, INSET_GAP);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        lblCounter.setFont(lblCounter.getFont().deriveFont(Font.BOLD));
        gbc.gridx = 0; 
        gbc.gridy = 0; 
        gbc.gridwidth = 2;
        panel.add(lblCounter, gbc);
        gbc.gridwidth = 1;

        int row = 1;
        addRow(panel, "Titolo:", txtTitle, row, gbc);
        row++;
        addRow(panel, "Durata (sec):", txtDuration, row, gbc);
        row++;
        addRow(panel, "N. Traccia:", txtTrack, row, gbc);
        row++;
        addRow(panel, "Descrizione:", txtDesc, row, gbc);
        row++;
        addRow(panel, "Generi (;):", txtGenres, row, gbc);
        row++;

        gbc.gridx = 0; 
        gbc.gridy = row; 
        gbc.gridwidth = 2;
        panel.add(new JSeparator(), gbc);
        gbc.gridwidth = 1;

        final DefaultListCellRenderer artistRenderer = new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getListCellRendererComponent(final JList<?> list, final Object value,
                                                        final int index, final boolean isSelected, 
                                                        final boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Artist) {
                    setText(((Artist) value).getStageName());
                }
                return this;
            }
        };
        comboCollab.setRenderer(artistRenderer);
        listCollabs.setCellRenderer(artistRenderer);
        if (availableArtists != null) {
            for (final Artist a : availableArtists) {
                if (a.getArtistCode() != mainArtistCode) {
                    comboCollab.addItem(a);
                }
            }
        }

        gbc.gridx = 0; 
        gbc.gridy = row; 
        panel.add(new JLabel("Collaboratori:"), gbc);
        gbc.gridx = 1;
        final JPanel collabCtrl = new JPanel(new BorderLayout(5, 0));
        collabCtrl.add(comboCollab, BorderLayout.CENTER);
        final JPanel collabBtn = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        collabBtn.add(btnAddCollab);
        collabBtn.add(btnRemoveCollab);
        collabCtrl.add(collabBtn, BorderLayout.EAST);
        panel.add(collabCtrl, gbc);
        row++;

        gbc.gridx = 1; 
        gbc.gridy = row;
        final JScrollPane scroll = new JScrollPane(listCollabs);
        scroll.setPreferredSize(new Dimension(COLLAB_LIST_WIDTH, COLLAB_LIST_HEIGHT));
        panel.add(scroll, gbc);
        row++;

        gbc.gridx = 0; 
        gbc.gridy = row; 
        gbc.gridwidth = 2;
        final JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        nav.add(btnPrev);
        nav.add(btnNext);
        panel.add(nav, gbc);
        row++;

        gbc.gridx = 0; 
        gbc.gridy = row; 
        gbc.gridwidth = 1;
        panel.add(btnCancel, gbc);
        gbc.gridx = 1;
        btnOk.setFont(btnOk.getFont().deriveFont(Font.BOLD));
        panel.add(btnOk, gbc);

        add(panel, BorderLayout.CENTER);

        btnAddCollab.addActionListener(e -> {
            final Artist sel = (Artist) comboCollab.getSelectedItem();
            if (sel != null && !collabModel.contains(sel)) {
                collabModel.addElement(sel);
            }
        });
        btnRemoveCollab.addActionListener(e -> {
            final int idx = listCollabs.getSelectedIndex();
            if (idx != -1) {
                collabModel.remove(idx);
            }
        });
        btnPrev.addActionListener(e -> navigate(-1));
        btnNext.addActionListener(e -> navigate(+1));
        btnCancel.addActionListener(e -> dispose());
        btnOk.addActionListener(e -> handleConfirm());

        loadSlotIntoForm();
        updateNavUi();
        getRootPane().setDefaultButton(btnOk);
        txtTrack.setEditable(false);
    }

    /**
     * Builds the dialog title including the main artist stage name and code.
     * 
     * @param albumType the selected album type.
     * @param mainArtistCode the main artist's ID.
     * @param available candidate artists.
     * 
     * @return the formatted dialog title.
     */
    private static String buildTitle(final String albumType, final int mainArtistCode,
                                     final List<Artist> available) {
        String stage = "Artista";
        if (available != null) {
            for (final Artist a : available) {
                if (a.getArtistCode() == mainArtistCode) {
                    stage = a.getStageName();
                    break;
                }
            }
        }
        return "Gestione Brani - " + stage + " (ID " + mainArtistCode + ") - " + albumType;
    }

    private void addRow(final JPanel panel, final String label, final JTextField field,
                        final int row, final GridBagConstraints gbc) {
        gbc.gridx = 0; 
        gbc.gridy = row;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void navigate(final int delta) {
        if (!saveCurrentIntoSlot()) {
            return;
        }
        final int next = currentIndex + delta;
        if (next < 0 || next >= pageCount) {
            return;
        }
        currentIndex = next;
        loadSlotIntoForm();
        updateNavUi();
    }

    private boolean saveCurrentIntoSlot() {
        if (txtTitle.getText().isBlank()) {
            slots.set(currentIndex, null);
            return true;
        }

        final int duration;
        try {
            duration = Integer.parseInt(txtDuration.getText().trim());
        } catch (final NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                "La durata deve essere un numero.", ERROR, JOptionPane.ERROR_MESSAGE);
            return false;
        }

        if (duration <= 0) {
            JOptionPane.showMessageDialog(this,
                "La durata deve essere maggiore di zero.",
                ERROR, JOptionPane.ERROR_MESSAGE);
            return false;
        }
        final int track = currentIndex + 1;
        final Set<String> normalizedGenres = new LinkedHashSet<>();

        for (final String rawGenre : txtGenres.getText().split(";")) {
            final String genre = rawGenre.trim();
            if (!genre.isEmpty()) {
            normalizedGenres.add(genre);
            }
        }

       final List<String> genres = List.copyOf(normalizedGenres);

        if (genres.isEmpty()) {
            JOptionPane.showMessageDialog(
            this,
            "Inserisci almeno un genere per la canzone.",
            ERROR,
            JOptionPane.ERROR_MESSAGE
        );
        return false;
        }

        final List<Integer> collabs = new ArrayList<>();
        for (int i = 0; i < collabModel.size(); i++) {
            collabs.add(collabModel.getElementAt(i).getArtistCode());
        }
        slots.set(currentIndex, new SongInput(
            txtTitle.getText().trim(), duration, track, txtDesc.getText().trim(),
            mainArtistCode, genres, collabs));

            return true;
    }

    private void loadSlotIntoForm() {
        final SongInput s = slots.get(currentIndex);
        if (s == null) {
            txtTitle.setText(""); 
            txtDuration.setText("");
            txtTrack.setText(String.valueOf(currentIndex + 1));
            txtDesc.setText(""); 
            txtGenres.setText(""); 
            collabModel.clear();
            return;
        }
        txtTitle.setText(s.getTitle());
        txtDuration.setText(String.valueOf(s.getDuration()));
        txtTrack.setText(String.valueOf(s.getTrackNumber()));
        txtDesc.setText(s.getDescription());
        txtGenres.setText(String.join(";", s.getGenres()));
        collabModel.clear();
        for (final Integer code : s.getCollabArtistCodes()) {
            final Artist a = artistByCode.get(code);
            if (a != null) {
                collabModel.addElement(a);
            }
        }
    }

    private void updateNavUi() {
        lblCounter.setText("Brano " + (currentIndex + 1) + " di " + pageCount);
        btnPrev.setEnabled(currentIndex > 0);
        btnNext.setEnabled(currentIndex < pageCount - 1);
    }

    private void handleConfirm() {
        if (!saveCurrentIntoSlot()) {
            return;
        }

        final List<SongInput> filtered = new ArrayList<>();
        int track = 1;

        for (final SongInput s : slots) {
            if (s != null) {
                filtered.add(new SongInput(
                    s.getTitle(), 
                    s.getDuration(), 
                    track,
                    s.getDescription(), 
                    mainArtistCode,
                    s.getGenres(), 
                    s.getCollabArtistCodes()));
                track++;
            }
        }
        if (filtered.size() < minSongs || filtered.size() > maxSongs) {
            JOptionPane.showMessageDialog(this,
                "Numero brani non valido: attesi " + minSongs + "-" + maxSongs
                    + ", inseriti " + filtered.size() + ".",
                ERROR, JOptionPane.ERROR_MESSAGE);
            return;
        }
        onConfirm.accept(filtered);
        dispose();
    }
}
