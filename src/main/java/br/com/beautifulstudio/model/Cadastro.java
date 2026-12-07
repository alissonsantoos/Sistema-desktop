package br.com.beautifulstudio.model;
public record Cadastro(long id,String nome,String detalhe,int numero,String email,String nascimento,String cargo,long salario,String cpf) {
 public Cadastro(long id,String nome,String detalhe,int numero){this(id,nome,detalhe,numero,"","","",0,"");}
 public String idade(){return nascimento==null||nascimento.isBlank()?"—":String.valueOf(java.time.Period.between(java.time.LocalDate.parse(nascimento),java.time.LocalDate.now()).getYears());}
 public enum Tipo { CLIENTES("Clientes"), PROFISSIONAIS("Profissionais"), SERVICOS("Serviços"); public final String titulo; Tipo(String t){titulo=t;} }
}
