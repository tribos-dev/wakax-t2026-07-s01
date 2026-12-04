package br.com.wakax.wakax_ecommerce.pedido.application.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProdutosMaisVendidosFilterRequest {

  @Schema(
      description = "Data inicial do período, no formato yyyy-MM-dd",
      example = "2026-01-01",
      required = true)
  private String dataInicio;

  @Schema(
      description = "Data final do período (inclusiva), no formato yyyy-MM-dd",
      example = "2026-12-31",
      required = true)
  private String dataFim;

  @Schema(
      description = "Quantidade máxima de produtos no ranking (de 1 a 100). Padrão: 10",
      example = "10",
      defaultValue = "10")
  private String limite;
}
