package br.com.wakax.wakax_ecommerce.pedido.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import br.com.wakax.wakax_ecommerce.pedido.application.repository.ProdutoMaisVendidoResumo;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;

@ExtendWith(MockitoExtension.class)
class PedidoInfraRepositoryTest {

  @Mock private PedidoJPARepository pedidoJPARepository;

  @InjectMocks private PedidoInfraRepository pedidoInfraRepository;

  @Test
  @DisplayName("Repassa período e status ao JPA e converte o limite em PageRequest(0, limite)")
  void deveRepassarFiltrosEConverterLimiteEmPageable() {
    LocalDateTime inicio = LocalDateTime.of(2026, 11, 1, 0, 0);
    LocalDateTime fimExclusivo = LocalDateTime.of(2026, 12, 1, 0, 0);
    Set<StatusPedido> status = Set.of(StatusPedido.PAGO, StatusPedido.ENTREGUE);
    List<ProdutoMaisVendidoResumo> resumos =
        List.of(
            new ProdutoMaisVendidoResumo(
                UUID.randomUUID(), "Cabo HDMI", 8L, new BigDecimal("200.00")));
    when(pedidoJPARepository.buscaProdutosMaisVendidos(
            eq(inicio), eq(fimExclusivo), eq(status), any(Pageable.class)))
        .thenReturn(resumos);

    List<ProdutoMaisVendidoResumo> response =
        pedidoInfraRepository.buscaProdutosMaisVendidos(inicio, fimExclusivo, status, 3);

    assertThat(response).isSameAs(resumos);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(pedidoJPARepository)
        .buscaProdutosMaisVendidos(
            eq(inicio), eq(fimExclusivo), eq(status), pageableCaptor.capture());
    assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
    assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(3);
  }

  @Test
  @DisplayName("Devolve lista vazia quando o JPA não encontra vendas")
  void deveRetornarListaVaziaQuandoJpaNaoEncontraVendas() {
    when(pedidoJPARepository.buscaProdutosMaisVendidos(any(), any(), any(), any(Pageable.class)))
        .thenReturn(List.of());

    List<ProdutoMaisVendidoResumo> response =
        pedidoInfraRepository.buscaProdutosMaisVendidos(
            LocalDateTime.of(2026, 1, 1, 0, 0),
            LocalDateTime.of(2026, 2, 1, 0, 0),
            Set.of(StatusPedido.PAGO),
            10);

    assertThat(response).isEmpty();
  }
}
