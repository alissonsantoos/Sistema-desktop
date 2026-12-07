package br.com.beautifulstudio.repository;
import br.com.beautifulstudio.model.Cadastro; import java.util.List;
public interface CadastroRepository { List<Cadastro> listar(Cadastro.Tipo t,String busca,boolean lixeira)throws Exception; void salvar(Cadastro.Tipo t,Cadastro r)throws Exception; void excluir(Cadastro.Tipo t,long id,boolean restaurar)throws Exception; }
