package br.com.wakax.wakax_ecommerce.pedido.infra;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.wakax.wakax_ecommerce.pedido.application.repository.ProdutoMaisVendidoResumo;
import br.com.wakax.wakax_ecommerce.pedido.domain.Pedido;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;

public interface PedidoJPARepository extends JpaRepository<Pedido, UUID> {

  @EntityGraph(
      attributePaths = {
        "itensPedido",
        "itensPedido.produto",
        "cliente",
        "cliente.pessoa",
        "enderecoEntrega"
      })
  Optional<Pedido> findById(UUID id);

  @Query(
      """
        SELECT p from Pedido p
        WHERE p.cliente.id = :idCliente
                AND (:#{#status} IS NULL OR p.status = :#{#status})
        """)
  Page<Pedido> findAllByClienteIdWithFilters(
      @Param("status") StatusPedido status, Pageable pageable, @Param("idCliente") UUID idCliente);

  @Query(
      """
        SELECT new br.com.wakax.wakax_ecommerce.pedido.application.repository.ProdutoMaisVendidoResumo(
                   pr.id, pr.descricao, SUM(i.quantidade), SUM(i.quantidade * i.valorUnitario))
        FROM ItemPedido i
        JOIN i.pedido p
        JOIN i.produto pr
        WHERE p.dataPedido >= :inicio
          AND p.dataPedido < :fimExclusivo
          AND p.status IN :statusValidos
        GROUP BY pr.id, pr.descricao
        ORDER BY SUM(i.quantidade) DESC,
                 SUM(i.quantidade * i.valorUnitario) DESC,
                 pr.descricao ASC,
                 pr.id ASC
        """)
  List<ProdutoMaisVendidoResumo> buscaProdutosMaisVendidos(
      @Param("inicio") LocalDateTime inicio,
      @Param("fimExclusivo") LocalDateTime fimExclusivo,
      @Param("statusValidos") Collection<StatusPedido> statusValidos,
      Pageable pageable);
}
