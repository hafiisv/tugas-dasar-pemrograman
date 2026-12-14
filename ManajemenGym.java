import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public class ManajemenGym extends JFrame {
    private static final String DATA_FILE = "gym-data.ser";
    private final List<Member> members = new ArrayList<>();
    private final List<Attendance> attendance = new ArrayList<>();
    private final DefaultTableModel memberModel = new DefaultTableModel(
        new String[]{"ID", "Nama", "Telepon", "Paket", "Mulai", "Berakhir", "Status"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel attendanceModel = new DefaultTableModel(
        new String[]{"ID Member", "Nama", "Tanggal", "Jam"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable memberTable = new JTable(memberModel);
    private final JTable attendanceTable = new JTable(attendanceModel);
    private final JLabel totalLabel = new JLabel("0");
    private final JLabel activeLabel = new JLabel("0");
    private final JLabel todayLabel = new JLabel("0");
    private final JTextField searchField = new JTextField(18);
    private final JTextField checkinField = new JTextField(14);

    static class Member implements Serializable {
        String id, name, phone, plan, start, end;
        Member(String id, String name, String phone, String plan, String start, String end) {
            this.id=id; this.name=name; this.phone=phone; this.plan=plan; this.start=start; this.end=end;
        }
        String status() {
            try { return LocalDate.parse(end).isBefore(LocalDate.now()) ? "Kedaluwarsa" : "Aktif"; }
            catch (Exception e) { return "Tidak diketahui"; }
        }
    }
    static class Attendance implements Serializable {
        String id, name, date, time;
        Attendance(String id, String name, String date, String time) {
            this.id=id; this.name=name; this.date=date; this.time=time;
        }
    }

    public ManajemenGym() {
        super("Manajemen Gym");
        loadData();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1050, 680);
        setMinimumSize(new Dimension(850, 560));
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(245,247,251));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(245,247,251));
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(22,34,57));
        header.setBorder(BorderFactory.createEmptyBorder(18,24,18,24));
        JLabel title = new JLabel("FITNESS CENTER  |  MANAJEMEN GYM");
        title.setForeground(Color.WHITE); title.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel subtitle = new JLabel("Sistem pengelolaan member dan absensi");
        subtitle.setForeground(new Color(190,203,222));
        JPanel headText = new JPanel(new GridLayout(2,1)); headText.setOpaque(false);
        headText.add(title); headText.add(subtitle); header.add(headText, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboardPanel());
        tabs.addTab("Data Member", membersPanel());
        tabs.addTab("Absensi", attendancePanel());
        tabs.addTab("Riwayat Absensi", historyPanel());
        root.add(tabs, BorderLayout.CENTER);
        add(root);
        refreshAll();
    }

    private JPanel dashboardPanel() {
        JPanel p = new JPanel(new BorderLayout(15,15));
        p.setBorder(BorderFactory.createEmptyBorder(25,25,25,25));
        p.setBackground(new Color(245,247,251));
        JLabel welcome = new JLabel("Ringkasan Gym");
        welcome.setFont(new Font("SansSerif", Font.BOLD, 25));
        JPanel cards = new JPanel(new GridLayout(1,3,15,15)); cards.setOpaque(false);
        cards.add(statCard("TOTAL MEMBER", totalLabel, new Color(43,91,160)));
        cards.add(statCard("MEMBER AKTIF", activeLabel, new Color(32,133,100)));
        cards.add(statCard("ABSENSI HARI INI", todayLabel, new Color(190,119,39)));
        JTextArea note = new JTextArea("Petunjuk singkat:\n1. Tambahkan data member pada menu Data Member.\n2. Masukkan ID member pada menu Absensi untuk mencatat check-in.\n3. Periksa riwayat kedatangan pada menu Riwayat Absensi.\n\nData tersimpan otomatis di file gym-data.ser pada folder aplikasi.");
        note.setEditable(false); note.setFont(new Font("SansSerif", Font.PLAIN, 14));
        note.setBackground(Color.WHITE); note.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225,230,238)), BorderFactory.createEmptyBorder(18,18,18,18)));
        p.add(welcome, BorderLayout.NORTH); p.add(cards, BorderLayout.CENTER); p.add(note, BorderLayout.SOUTH);
        return p;
    }

    private JPanel statCard(String heading, JLabel value, Color color) {
        JPanel c = new JPanel(new BorderLayout(8,8));
        c.setBackground(Color.WHITE); c.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,5,0,0,color), BorderFactory.createEmptyBorder(18,18,18,18)));
        JLabel h = new JLabel(heading); h.setForeground(new Color(100,110,125));
        value.setFont(new Font("SansSerif", Font.BOLD, 34)); value.setForeground(color);
        c.add(h, BorderLayout.NORTH); c.add(value, BorderLayout.CENTER);
        return c;
    }

    private JPanel membersPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(new Color(245,247,251));
        p.setBorder(BorderFactory.createEmptyBorder(22,22,22,22));

        // Judul halaman
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Data Member");
        title.setFont(new Font("SansSerif", Font.BOLD, 25));
        title.setForeground(new Color(28,40,59));
        JLabel subtitle = new JLabel("Kelola informasi, masa aktif, dan data keanggotaan gym.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(new Color(105,116,132));
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subtitle);

        // Toolbar: pencarian dan tombol pengelolaan
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(14,0,12,0));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        searchPanel.setOpaque(false);
        JLabel searchLabel = new JLabel("Cari member:");
        searchLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        searchField.setPreferredSize(new Dimension(210, 36));
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(205,213,224)),
            BorderFactory.createEmptyBorder(5,9,5,9)));
        searchPanel.add(searchLabel);
        searchPanel.add(searchField);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 5));
        actions.setOpaque(false);
        JButton add = button("+  Tambah Member");
        JButton edit = button("Edit Data");
        JButton del = button("Hapus");
        JButton export = button("Ekspor CSV");
        styleActionButton(add, new Color(28,145,94), new Font("SansSerif", Font.BOLD, 13));
        styleActionButton(edit, new Color(43,91,160), new Font("SansSerif", Font.BOLD, 12));
        styleActionButton(del, new Color(190,65,65), new Font("SansSerif", Font.BOLD, 12));
        styleActionButton(export, new Color(91,103,122), new Font("SansSerif", Font.BOLD, 12));
        add.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(22,125,79)),
            BorderFactory.createEmptyBorder(10,16,10,16)));
        actions.add(add);
        actions.add(edit);
        actions.add(del);
        actions.add(export);
        toolbar.add(searchPanel, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(heading, BorderLayout.NORTH);
        north.add(toolbar, BorderLayout.SOUTH);

        // Tabel dibungkus panel putih agar data lebih mudah dibaca
        styleTable(memberTable);
        memberTable.setFillsViewportHeight(true);
        memberTable.setShowGrid(false);
        memberTable.setIntercellSpacing(new Dimension(0,1));
        memberTable.setSelectionBackground(new Color(219,233,250));
        memberTable.setSelectionForeground(new Color(28,40,59));
        memberTable.getTableHeader().setBackground(new Color(232,238,247));
        memberTable.getTableHeader().setForeground(new Color(42,56,76));
        memberTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        memberTable.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (!selected) c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(247,249,252));
                setBorder(BorderFactory.createEmptyBorder(0,10,0,10));
                return c;
            }
        });
        memberTable.getColumnModel().getColumn(0).setPreferredWidth(95);
        memberTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        memberTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        memberTable.getColumnModel().getColumn(3).setPreferredWidth(110);

        JScrollPane scroll = new JScrollPane(memberTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(222,228,237)));
        scroll.getViewport().setBackground(Color.WHITE);
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(222,228,237)),
            BorderFactory.createEmptyBorder(1,1,1,1)));
        tableCard.add(scroll, BorderLayout.CENTER);

        searchField.addActionListener(e -> filterMembers());
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e){filterMembers();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){filterMembers();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){filterMembers();}
        });
        add.addActionListener(e -> memberDialog(null));
        edit.addActionListener(e -> { int r=memberTable.getSelectedRow(); if(r>=0) memberDialog(findMember(memberModel.getValueAt(r,0).toString())); else msg("Pilih member terlebih dahulu."); });
        del.addActionListener(e -> deleteMember());
        export.addActionListener(e -> exportMembers());

        p.add(north, BorderLayout.NORTH);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

    private void styleActionButton(JButton b, Color color, Font font) {
        b.setFont(font);
        b.setForeground(Color.WHITE);
        b.setBackground(color);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(9,13,9,13));
    }

    private JPanel attendancePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(new Color(245,247,251));
        JPanel box = new JPanel(new GridBagLayout());
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(225,230,238)),
            BorderFactory.createEmptyBorder(30,35,30,35)));
        GridBagConstraints g = new GridBagConstraints(); g.insets=new Insets(9,9,9,9); g.fill=GridBagConstraints.HORIZONTAL;
        JLabel h = new JLabel("CHECK-IN MEMBER"); h.setFont(new Font("SansSerif",Font.BOLD,23));
        JLabel info = new JLabel("Masukkan ID member untuk mencatat kehadiran.");
        JButton check = button("Check-in");
        g.gridx=0;g.gridy=0;g.gridwidth=2;box.add(h,g);
        g.gridy++;box.add(info,g);
        g.gridy++;g.gridwidth=1;box.add(new JLabel("ID Member"),g);
        g.gridx=1;box.add(checkinField,g);
        g.gridx=0;g.gridy++;g.gridwidth=2;box.add(check,g);
        check.addActionListener(e -> checkIn());
        p.add(box);
        return p;
    }

    private JPanel historyPanel() {
        JPanel p = new JPanel(new BorderLayout(10,10));
        p.setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton export = button("Ekspor Riwayat CSV");
        JButton refresh = button("Perbarui");
        top.add(new JLabel("Catatan absensi terbaru ditampilkan di bawah.")); top.add(refresh); top.add(export);
        refresh.addActionListener(e -> refreshAttendance());
        export.addActionListener(e -> exportAttendance());
        styleTable(attendanceTable);
        p.add(top,BorderLayout.NORTH); p.add(new JScrollPane(attendanceTable),BorderLayout.CENTER);
        return p;
    }

    private JButton button(String text) {
        JButton b = new JButton(text); b.setFocusPainted(false);
        b.setBackground(new Color(36,83,145)); b.setForeground(Color.WHITE);
        b.setBorder(BorderFactory.createEmptyBorder(9,14,9,14));
        return b;
    }
    private void styleTable(JTable t) {
        t.setRowHeight(34);
        t.setFont(new Font("SansSerif",Font.PLAIN,13));
        t.setForeground(new Color(45,55,72));
        t.setBackground(Color.WHITE);
        t.getTableHeader().setFont(new Font("SansSerif",Font.BOLD,13));
        t.getTableHeader().setReorderingAllowed(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setShowVerticalLines(false);
    }
    private void memberDialog(Member old) {
        JTextField id=new JTextField(old==null? "MBR"+(1000+members.size()+1):old.id);
        JTextField name=new JTextField(old==null?"":old.name);
        JTextField phone=new JTextField(old==null?"":old.phone);
        JTextField plan=new JTextField(old==null?"Bulanan":old.plan);
        JTextField start=new JTextField(old==null?LocalDate.now().toString():old.start);
        JTextField end=new JTextField(old==null?LocalDate.now().plusMonths(1).toString():old.end);
        JPanel form=new JPanel(new GridLayout(0,2,8,8));
        form.add(new JLabel("ID Member"));form.add(id);form.add(new JLabel("Nama"));form.add(name);
        form.add(new JLabel("Telepon"));form.add(phone);form.add(new JLabel("Paket"));form.add(plan);
        form.add(new JLabel("Tanggal mulai (YYYY-MM-DD)"));form.add(start);
        form.add(new JLabel("Tanggal berakhir (YYYY-MM-DD)"));form.add(end);
        int result=JOptionPane.showConfirmDialog(this,form,old==null?"Tambah Member":"Edit Member",JOptionPane.OK_CANCEL_OPTION);
        if(result!=JOptionPane.OK_OPTION)return;
        try {
            if(id.getText().trim().isEmpty()||name.getText().trim().isEmpty()) throw new IllegalArgumentException("ID dan nama wajib diisi.");
            LocalDate.parse(start.getText().trim()); LocalDate.parse(end.getText().trim());
            if(LocalDate.parse(end.getText().trim()).isBefore(LocalDate.parse(start.getText().trim()))) throw new IllegalArgumentException("Tanggal berakhir tidak boleh sebelum tanggal mulai.");
            Member duplicate=findMember(id.getText().trim());
            if(duplicate!=null && duplicate!=old) throw new IllegalArgumentException("ID member sudah digunakan.");
            Member m=new Member(id.getText().trim(),name.getText().trim(),phone.getText().trim(),plan.getText().trim(),start.getText().trim(),end.getText().trim());
            if(old==null)members.add(m); else { int index=members.indexOf(old); members.set(index,m); }
            saveData(); refreshAll();
        } catch(Exception ex){msg("Data tidak valid: "+ex.getMessage());}
    }
    private Member findMember(String id) { for(Member m:members) if(m.id.equalsIgnoreCase(id)) return m; return null; }
    private void deleteMember() {
        int r=memberTable.getSelectedRow(); if(r<0){msg("Pilih member terlebih dahulu.");return;}
        String id=memberModel.getValueAt(r,0).toString();
        if(JOptionPane.showConfirmDialog(this,"Hapus member "+id+"?","Konfirmasi",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
            members.remove(findMember(id)); saveData(); refreshAll();
        }
    }
    private void checkIn() {
        String id=checkinField.getText().trim(); Member m=findMember(id);
        if(m==null){msg("ID member tidak ditemukan.");return;}
        if(!m.status().equals("Aktif")){msg("Keanggotaan sudah kedaluwarsa. Periksa masa berlaku member.");return;}
        String date=LocalDate.now().toString(), time=LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        attendance.add(0,new Attendance(m.id,m.name,date,time));
        saveData(); refreshAll(); checkinField.setText("");
        msg("Check-in berhasil: "+m.name+" ("+time+")");
    }
    private void filterMembers() {
        String q=searchField.getText().toLowerCase(Locale.ROOT); memberModel.setRowCount(0);
        for(Member m:members) if(m.id.toLowerCase().contains(q)||m.name.toLowerCase().contains(q)||m.phone.toLowerCase().contains(q))
            memberModel.addRow(new Object[]{m.id,m.name,m.phone,m.plan,m.start,m.end,m.status()});
    }
    private void refreshAll() {
        filterMembers(); refreshAttendance();
        totalLabel.setText(""+members.size());
        activeLabel.setText(""+members.stream().filter(m->m.status().equals("Aktif")).count());
        todayLabel.setText(""+attendance.stream().filter(a->a.date.equals(LocalDate.now().toString())).count());
    }
    private void refreshAttendance() {
        attendanceModel.setRowCount(0);
        for(Attendance a:attendance) attendanceModel.addRow(new Object[]{a.id,a.name,a.date,a.time});
    }
    private void exportMembers() {
        JFileChooser c=new JFileChooser(); c.setSelectedFile(new File("data-member.csv"));
        if(c.showSaveDialog(this)==JFileChooser.APPROVE_OPTION) try(PrintWriter w=new PrintWriter(new OutputStreamWriter(new FileOutputStream(c.getSelectedFile()),"UTF-8"))){
            w.println("ID,Nama,Telepon,Paket,Tanggal Mulai,Tanggal Berakhir,Status");
            for(Member m:members) w.println(csv(m.id)+","+csv(m.name)+","+csv(m.phone)+","+csv(m.plan)+","+m.start+","+m.end+","+m.status());
            msg("Data member berhasil diekspor.");
        }catch(Exception ex){msg("Gagal ekspor: "+ex.getMessage());}
    }
    private void exportAttendance() {
        JFileChooser c=new JFileChooser(); c.setSelectedFile(new File("riwayat-absensi.csv"));
        if(c.showSaveDialog(this)==JFileChooser.APPROVE_OPTION) try(PrintWriter w=new PrintWriter(new OutputStreamWriter(new FileOutputStream(c.getSelectedFile()),"UTF-8"))){
            w.println("ID Member,Nama,Tanggal,Jam");
            for(Attendance a:attendance) w.println(csv(a.id)+","+csv(a.name)+","+a.date+","+a.time);
            msg("Riwayat absensi berhasil diekspor.");
        }catch(Exception ex){msg("Gagal ekspor: "+ex.getMessage());}
    }
    private String csv(String s){return "\""+s.replace("\"","\"\"")+"\"";}
    private void saveData() {
        try(ObjectOutputStream out=new ObjectOutputStream(new FileOutputStream(DATA_FILE))){
            out.writeObject(members); out.writeObject(attendance);
        }catch(Exception e){msg("Gagal menyimpan data: "+e.getMessage());}
    }
    @SuppressWarnings("unchecked")
    private void loadData() {
        File f=new File(DATA_FILE); if(!f.exists())return;
        try(ObjectInputStream in=new ObjectInputStream(new FileInputStream(f))){
            members.addAll((List<Member>)in.readObject()); attendance.addAll((List<Attendance>)in.readObject());
        }catch(Exception e){JOptionPane.showMessageDialog(null,"Data sebelumnya tidak dapat dibaca: "+e.getMessage());}
    }
    private void msg(String s){JOptionPane.showMessageDialog(this,s);}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch(Exception ignored){}
            new ManajemenGym().setVisible(true);
        });
    }
}
