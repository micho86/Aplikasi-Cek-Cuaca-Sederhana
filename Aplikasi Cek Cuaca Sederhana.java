import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

public class WeatherApp extends JFrame {
    private JComboBox<String> cityComboBox;
    private JTextField cityField;
    private JLabel weatherLabel, iconLabel;
    private JButton checkButton, saveButton, loadButton;
    private JTable table;
    private DefaultTableModel tableModel;
    private java.util.List<String> favorites = new ArrayList<>();

    private static final String API_KEY = "MASUKKAN_API_KEY_KAMU_DI_SINI";
    private static final String FAVORITES_FILE = "favorites.txt";
    private static final String DATA_FILE = "weather_data.csv";

    public WeatherApp() {
        setTitle("🌤️ Aplikasi Cek Cuaca Sederhana");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(650, 500);
        setLocationRelativeTo(null);

        // Panel Utama
        JPanel mainPanel = new JPanel(new BorderLayout());
        JPanel topPanel = new JPanel(new FlowLayout());
        JPanel resultPanel = new JPanel(new BorderLayout());

        // Komponen Input
        cityComboBox = new JComboBox<>();
        cityComboBox.addItem("Pilih Kota Favorit");
        loadFavorites();

        cityField = new JTextField(15);
        checkButton = new JButton("Cek Cuaca");
        saveButton = new JButton("Simpan ke CSV");
        loadButton = new JButton("Muat Data CSV");

        topPanel.add(new JLabel("Kota: "));
        topPanel.add(cityField);
        topPanel.add(checkButton);
        topPanel.add(cityComboBox);

        // Label Hasil Cuaca
        weatherLabel = new JLabel("Informasi cuaca akan tampil di sini.", SwingConstants.CENTER);
        iconLabel = new JLabel("", SwingConstants.CENTER);

        resultPanel.add(iconLabel, BorderLayout.CENTER);
        resultPanel.add(weatherLabel, BorderLayout.SOUTH);

        // Tabel Data Cuaca
        tableModel = new DefaultTableModel(new Object[]{"Kota", "Suhu (°C)", "Kondisi"}, 0);
        table = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(table);

        JPanel bottomPanel = new JPanel();
        bottomPanel.add(saveButton);
        bottomPanel.add(loadButton);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(resultPanel, BorderLayout.CENTER);
        mainPanel.add(scrollPane, BorderLayout.SOUTH);
        mainPanel.add(bottomPanel, BorderLayout.PAGE_END);

        add(mainPanel);

        // Event Listener
        checkButton.addActionListener(e -> checkWeather());
        cityComboBox.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED && cityComboBox.getSelectedIndex() > 0) {
                cityField.setText((String) cityComboBox.getSelectedItem());
            }
        });

        saveButton.addActionListener(e -> saveTableData());
        loadButton.addActionListener(e -> loadTableData());
    }

    private void checkWeather() {
        String city = cityField.getText().trim();
        if (city.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Masukkan nama kota!");
            return;
        }

        try {
            String urlString = "https://api.openweathermap.org/data/2.5/weather?q=" + URLEncoder.encode(city, StandardCharsets.UTF_8)
                    + "&appid=" + API_KEY + "&units=metric&lang=id";
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder jsonSB = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) jsonSB.append(line);
            reader.close();

            JSONObject json = new JSONObject(jsonSB.toString());
            double temp = json.getJSONObject("main").getDouble("temp");
            String weatherMain = json.getJSONArray("weather").getJSONObject(0).getString("main");
            String description = json.getJSONArray("weather").getJSONObject(0).getString("description");

            weatherLabel.setText("<html><h3>Kota: " + city + "</h3>"
                    + "Suhu: " + temp + "°C<br>"
                    + "Kondisi: " + description + "</html>");
            iconLabel.setIcon(getWeatherIcon(weatherMain));

            // Tambahkan ke tabel
            tableModel.addRow(new Object[]{city, temp, description});

            // Simpan ke favorit jika belum ada
            if (!favorites.contains(city)) {
                favorites.add(city);
                cityComboBox.addItem(city);
                saveFavorites();
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal mendapatkan data cuaca: " + ex.getMessage());
        }
    }

    private ImageIcon getWeatherIcon(String condition) {
        String iconPath = switch (condition.toLowerCase()) {
            case "clear" -> "icons/sunny.png";
            case "clouds" -> "icons/cloudy.png";
            case "rain" -> "icons/rain.png";
            case "thunderstorm" -> "icons/storm.png";
            case "snow" -> "icons/snow.png";
            default -> "icons/default.png";
        };
        return new ImageIcon(iconPath);
    }

    private void saveFavorites() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(FAVORITES_FILE))) {
            for (String city : favorites) writer.write(city + "\n");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadFavorites() {
        File file = new File(FAVORITES_FILE);
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String city;
                while ((city = reader.readLine()) != null) {
                    favorites.add(city);
                    cityComboBox.addItem(city);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void saveTableData() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(DATA_FILE))) {
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                pw.println(tableModel.getValueAt(i, 0) + "," +
                        tableModel.getValueAt(i, 1) + "," +
                        tableModel.getValueAt(i, 2));
            }
            JOptionPane.showMessageDialog(this, "Data cuaca berhasil disimpan ke " + DATA_FILE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan data: " + e.getMessage());
        }
    }

    private void loadTableData() {
        try (BufferedReader br = new BufferedReader(new FileReader(DATA_FILE))) {
            String line;
            tableModel.setRowCount(0); // clear tabel
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                tableModel.addRow(parts);
            }
            JOptionPane.showMessageDialog(this, "Data cuaca berhasil dimuat.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat data: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new WeatherApp().setVisible(true));
    }
}
