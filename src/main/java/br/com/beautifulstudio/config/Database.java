package br.com.beautifulstudio.config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

/** Acesso ao banco SQLite local e migrações aditivas (nunca apagam dados do usuário). */
public final class Database {

    private Database() {}

    private static final String[][] COLUNAS_NOVAS = {
        {"usuarios", "nome", "TEXT NOT NULL DEFAULT ''"},
        {"usuarios", "ativo", "INTEGER NOT NULL DEFAULT 1"},
        {"clientes", "cpf", "TEXT"},
        {"clientes", "email", "TEXT NOT NULL DEFAULT ''"},
        {"clientes", "nascimento", "TEXT NOT NULL DEFAULT ''"},
        {"profissionais", "cargo", "TEXT NOT NULL DEFAULT ''"},
        {"profissionais", "salario_centavos", "INTEGER NOT NULL DEFAULT 0 CHECK(salario_centavos>=0)"}
    };

    public static Path arquivo() {
        return Path.of(System.getProperty("user.home"), "BeautifulStudio", "dados", "beautiful_studio.db");
    }

    public static Connection open() throws Exception {
        Files.createDirectories(arquivo().getParent());
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + arquivo());
        try (var s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys=ON");
            s.execute("PRAGMA busy_timeout=5000");
        } catch (Exception e) {
            c.close();
            throw e;
        }
        return c;
    }

    public static void init() throws Exception {
        try (var c = open(); var in = Database.class.getResourceAsStream("/database/schema.sql"); var s = c.createStatement()) {
            c.setAutoCommit(false);
            for (String sql : new String(in.readAllBytes(), StandardCharsets.UTF_8).split(";")) {
                if (!sql.isBlank()) s.execute(sql);
            }
            for (String[] t : new String[][]{{"clientes", "cliente_id"}, {"profissionais", "profissional_id"}, {"servicos", "servico_id"}}) {
                if (!temColuna(s, t[0], "excluido_em")) s.execute("ALTER TABLE " + t[0] + " ADD COLUMN excluido_em TEXT");
                // lixeira: remove definitivamente após 7 dias, exceto o que a agenda ainda referencia
                s.executeUpdate("DELETE FROM " + t[0] + " WHERE excluido_em <= datetime('now','-7 days') AND id NOT IN (SELECT " + t[1] + " FROM agendamentos)");
            }
            for (String[] col : COLUNAS_NOVAS) {
                if (!temColuna(s, col[0], col[1])) s.execute("ALTER TABLE " + col[0] + " ADD COLUMN " + col[1] + " " + col[2]);
            }
            s.execute("CREATE UNIQUE INDEX IF NOT EXISTS clientes_cpf ON clientes(cpf) WHERE cpf IS NOT NULL AND cpf<>''");
            c.commit();
        }
    }

    private static boolean temColuna(java.sql.Statement s, String tabela, String coluna) throws Exception {
        try (var r = s.executeQuery("PRAGMA table_info(" + tabela + ")")) {
            while (r.next()) if (r.getString("name").equals(coluna)) return true;
        }
        return false;
    }
}
