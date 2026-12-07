package br.com.wakax.wakax_ecommerce.pedido.application.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.wakax.wakax_ecommerce.pedido.domain.Pedido;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;

public interface PedidoRepository {

  Pedido salva(Pedido pedido);

  Pedido buscaPedidoPorId(UUID idPedido);

  Page<Pedido> buscarPedidosPorClienteComFiltro(
      StatusPedido status, Pageable pageable, UUID idCliente);

  List<ProdutoMaisVendidoResumo> buscaProdutosMaisVendidos(
      LocalDateTime inicio,
      LocalDateTime fimExclusivo,
      Collection<StatusPedido> statusValidos,
      int limite);
}
