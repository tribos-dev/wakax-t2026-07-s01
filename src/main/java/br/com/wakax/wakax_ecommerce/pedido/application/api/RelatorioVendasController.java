package br.com.wakax.wakax_ecommerce.pedido.application.api;

import java.util.List;

import org.springframework.web.bind.annotation.RestController;

import br.com.wakax.wakax_ecommerce.pedido.application.api.request.ProdutosMaisVendidosFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.ProdutoMaisVendidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.service.RelatorioVendasService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RestController
@RequiredArgsConstructor
@Log4j2
public class RelatorioVendasController implements RelatorioVendasAPI {
  private final RelatorioVendasService relatorioVendasService;

  @Override
  public List<ProdutoMaisVendidoResponse> buscaProdutosMaisVendidos(
      ProdutosMaisVendidosFilterRequest filtro) {
    log.debug("[start] RelatorioVendasController - buscaProdutosMaisVendidos");
    List<ProdutoMaisVendidoResponse> ranking =
        relatorioVendasService.buscaProdutosMaisVendidos(filtro);
    log.debug("[finish] RelatorioVendasController - buscaProdutosMaisVendidos");
    return ranking;
  }
}
