package br.com.wakax.wakax_ecommerce.pedido.application.service;

import java.util.List;

import br.com.wakax.wakax_ecommerce.pedido.application.api.request.ProdutosMaisVendidosFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.ProdutoMaisVendidoResponse;

public interface RelatorioVendasService {

  List<ProdutoMaisVendidoResponse> buscaProdutosMaisVendidos(
      ProdutosMaisVendidosFilterRequest filtro);
}
