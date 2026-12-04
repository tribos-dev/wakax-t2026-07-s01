package br.com.wakax.wakax_ecommerce.pedido.application.api.response;

import java.math.BigDecimal;
import java.util.UUID;

import br.com.wakax.wakax_ecommerce.pedido.application.repository.ProdutoMaisVendidoResumo;
import lombok.Value;

@Value
public class ProdutoMaisVendidoResponse {
  UUID idProduto;
  String descricao;
  Long quantidadeVendida;
  BigDecimal receitaBruta;

  public ProdutoMaisVendidoResponse(ProdutoMaisVendidoResumo resumo) {
    this.idProduto = resumo.getIdProduto();
    this.descricao = resumo.getDescricao();
    this.quantidadeVendida = resumo.getQuantidadeVendida();
    this.receitaBruta = resumo.getReceitaBruta();
  }
}
