package br.com.wakax.wakax_ecommerce.pedido.application.repository;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProdutoMaisVendidoResumo {
  private final UUID idProduto;
  private final String descricao;
  private final Long quantidadeVendida;
  private final BigDecimal receitaBruta;
}
