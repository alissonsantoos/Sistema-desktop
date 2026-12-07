package br.com.beautifulstudio.dao;
import br.com.beautifulstudio.config.Database;
import java.sql.*;import java.util.*;
public class OperacaoDAO {
 public List<Object[]> consulta(String sql,Object... args)throws Exception{try(var c=Database.open()){return consulta(c,sql,args);}}
 public List<Object[]> consulta(Connection c,String sql,Object... args)throws Exception{var out=new ArrayList<Object[]>();try(var p=c.prepareStatement(sql)){bind(p,args);try(var r=p.executeQuery()){int n=r.getMetaData().getColumnCount();while(r.next()){Object[] row=new Object[n];for(int i=0;i<n;i++)row[i]=r.getObject(i+1);out.add(row);}}}return out;}
 public int executar(Connection c,String sql,Object... args)throws Exception{try(var p=c.prepareStatement(sql)){bind(p,args);return p.executeUpdate();}}
 private void bind(PreparedStatement p,Object[] args)throws SQLException{for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);}
 public interface Trabalho{void executar(Connection c)throws Exception;}
 public void transacao(Trabalho t)throws Exception{try(var c=Database.open()){c.setAutoCommit(false);try{t.executar(c);c.commit();}catch(Exception e){c.rollback();throw e;}}}
}
