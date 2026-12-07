package br.com.wakax.wakax_ecommerce.pedido.application.api;

import java.util.List;

import org.springdoc.api.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.wakax.wakax_ecommerce.pedido.application.api.request.ProdutosMaisVendidosFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.ProdutoMaisVendidoResponse;

@RestController
@RequestMapping("/relatorios/vendas")
public interface RelatorioVendasAPI {

  @GetMapping("/produtos-mais-vendidos")
  @ResponseStatus(HttpStatus.OK)
  List<ProdutoMaisVendidoResponse> buscaProdutosMaisVendidos(
      @ParameterObject @ModelAttribute ProdutosMaisVendidosFilterRequest filtro);
}
