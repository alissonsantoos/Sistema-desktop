package br.com.beautifulstudio.model;

public record Usuario(String email, String perfil, String nome) {
    public Usuario(String email, String perfil) { this(email, perfil, ""); }

    /** Nome para exibição: nome cadastrado ou, na falta dele, o e-mail. */
    public String exibicao() { return nome == null || nome.isBlank() ? email : nome; }
}
