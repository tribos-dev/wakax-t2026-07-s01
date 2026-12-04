package br.com.wakax.wakax_ecommerce.pedido.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.ProdutosMaisVendidosFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.ProdutoMaisVendidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.repository.PedidoRepository;
import br.com.wakax.wakax_ecommerce.pedido.application.repository.ProdutoMaisVendidoResumo;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;

@ExtendWith(MockitoExtension.class)
class RelatorioVendasApplicationServiceTest {

  @Mock private PedidoRepository pedidoRepository;

  @InjectMocks private RelatorioVendasApplicationService relatorioVendasService;

  @Test
  @DisplayName("Cenário 1: retorna o ranking do período, na ordem do repositório, com limite")
  void deveRetornarRankingDoPeriodoComLimiteInformado() {
    UUID idCabo = UUID.randomUUID();
    UUID idMouse = UUID.randomUUID();
    List<ProdutoMaisVendidoResumo> resumos =
        List.of(
            new ProdutoMaisVendidoResumo(idCabo, "Cabo HDMI", 26L, new BigDecimal("650.00")),
            new ProdutoMaisVendidoResumo(idMouse, "Mouse Gamer", 9L, new BigDecimal("1080.00")));
    when(pedidoRepository.buscaProdutosMaisVendidos(
            eq(LocalDateTime.of(2026, 11, 1, 0, 0)),
            eq(LocalDateTime.of(2026, 12, 1, 0, 0)),
            eq(RelatorioVendasApplicationService.STATUS_CONTAM_COMO_VENDA),
            eq(2)))
        .thenReturn(resumos);

    List<ProdutoMaisVendidoResponse> response =
        relatorioVendasService.buscaProdutosMaisVendidos(
            criaFiltro(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 2));

    assertThat(response).hasSize(2);
    assertThat(response.get(0).getIdProduto()).isEqualTo(idCabo);
    assertThat(response.get(0).getDescricao()).isEqualTo("Cabo HDMI");
    assertThat(response.get(0).getQuantidadeVendida()).isEqualTo(26L);
    assertThat(response.get(0).getReceitaBruta()).isEqualByComparingTo("650.00");
    assertThat(response.get(1).getIdProduto()).isEqualTo(idMouse);
    assertThat(response.get(1).getQuantidadeVendida()).isEqualTo(9L);
    assertThat(response.get(1).getReceitaBruta()).isEqualByComparingTo("1080.00");
  }

  @Test
  @DisplayName("Inclui o dia final inteiro: dataFim vira o início do dia seguinte (exclusivo)")
  void deveTratarDataFimComoInclusiva() {
    when(pedidoRepository.buscaProdutosMaisVendidos(any(), any(), any(), anyInt()))
        .thenReturn(List.of());

    relatorioVendasService.buscaProdutosMaisVendidos(
        criaFiltro(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), 5));

    verify(pedidoRepository)
        .buscaProdutosMaisVendidos(
            eq(LocalDateTime.of(2026, 12, 1, 0, 0)),
            eq(LocalDateTime.of(2026, 12, 2, 0, 0)),
            any(),
            eq(5));
  }

  @Test
  @DisplayName("Usa o limite padrão (10) quando o limite não é informado")
  void deveUsarLimitePadraoQuandoLimiteNaoInformado() {
    when(pedidoRepository.buscaProdutosMaisVendidos(any(), any(), any(), anyInt()))
        .thenReturn(List.of());

    relatorioVendasService.buscaProdutosMaisVendidos(
        criaFiltro(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1), null));

    verify(pedidoRepository).buscaProdutosMaisVendidos(any(), any(), any(), eq(10));
  }

  @ParameterizedTest(name = "limite {0} é aceito")
  @ValueSource(ints = {1, 100})
  @DisplayName("Aceita os limites mínimo (1) e máximo (100)")
  void deveAceitarLimitesNosExtremos(int limite) {
    when(pedidoRepository.buscaProdutosMaisVendidos(any(), any(), any(), anyInt()))
        .thenReturn(List.of());

    relatorioVendasService.buscaProdutosMaisVendidos(
        criaFiltro(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1), limite));

    verify(pedidoRepository).buscaProdutosMaisVendidos(any(), any(), any(), eq(limite));
  }

  @Test
  @DisplayName("Considera como venda apenas pedidos PAGO, ENVIADO e ENTREGUE")
  void deveConsiderarApenasStatusDeVenda() {
    when(pedidoRepository.buscaProdutosMaisVendidos(any(), any(), any(), anyInt()))
        .thenReturn(List.of());

    relatorioVendasService.buscaProdutosMaisVendidos(
        criaFiltro(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1), null));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<Collection<StatusPedido>> statusCaptor =
        ArgumentCaptor.forClass(Collection.class);
    verify(pedidoRepository)
        .buscaProdutosMaisVendidos(any(), any(), statusCaptor.capture(), anyInt());
    assertThat(statusCaptor.getValue())
        .containsExactlyInAnyOrder(StatusPedido.PAGO, StatusPedido.ENVIADO, StatusPedido.ENTREGUE);
  }

  @Test
  @DisplayName("Cenário 3: sem vendas no período retorna lista vazia, sem erro")
  void deveRetornarListaVaziaQuandoNaoHaVendasNoPeriodo() {
    when(pedidoRepository.buscaProdutosMaisVendidos(any(), any(), any(), anyInt()))
        .thenReturn(List.of());

    List<ProdutoMaisVendidoResponse> response =
        relatorioVendasService.buscaProdutosMaisVendidos(
            criaFiltro(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null));

    assertThat(response).isNotNull().isEmpty();
  }

  @Test
  @DisplayName("Rejeita período com dataInicio posterior à dataFim")
  void deveLancarPeriodoInvalidoQuandoDataInicioMaiorQueDataFim() {
    ProdutosMaisVendidosFilterRequest filtro =
        criaFiltro(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null);

    verificaPeriodoInvalido(filtro);
  }

  @Test
  @DisplayName("Rejeita período sem dataInicio")
  void deveLancarPeriodoInvalidoQuandoDataInicioAusente() {
    verificaPeriodoInvalido(criaFiltro(null, LocalDate.of(2026, 12, 1), null));
  }

  @Test
  @DisplayName("Rejeita período sem dataFim")
  void deveLancarPeriodoInvalidoQuandoDataFimAusente() {
    verificaPeriodoInvalido(criaFiltro(LocalDate.of(2026, 1, 1), null, null));
  }

  @ParameterizedTest(name = "limite {0} é rejeitado")
  @ValueSource(ints = {0, -1, 101})
  @DisplayName("Rejeita limite fora do intervalo de 1 a 100")
  void deveLancarLimiteInvalidoQuandoLimiteForaDoIntervalo(int limite) {
    verificaLimiteInvalido(criaFiltro(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1), limite));
  }

  @ParameterizedTest(name = "limite \"{0}\" é rejeitado")
  @ValueSource(strings = {"abc", "1.5", "10x"})
  @DisplayName("Rejeita limite não numérico")
  void deveLancarLimiteInvalidoQuandoLimiteNaoNumerico(String limiteInvalido) {
    verificaLimiteInvalido(criaFiltroTexto("2026-01-01", "2026-12-01", limiteInvalido));
  }

  @Test
  @DisplayName("Limite em branco é tratado como não informado (usa o padrão 10)")
  void deveUsarLimitePadraoQuandoLimiteEmBranco() {
    when(pedidoRepository.buscaProdutosMaisVendidos(any(), any(), any(), anyInt()))
        .thenReturn(List.of());

    relatorioVendasService.buscaProdutosMaisVendidos(
        criaFiltroTexto("2026-01-01", "2026-12-01", " "));

    verify(pedidoRepository).buscaProdutosMaisVendidos(any(), any(), any(), eq(10));
  }

  @ParameterizedTest(name = "data \"{0}\" é rejeitada")
  @ValueSource(strings = {"abc", "2026-13-45", "01/12/2026"})
  @DisplayName("Rejeita data em formato inválido (esperado yyyy-MM-dd)")
  void deveLancarPeriodoInvalidoQuandoDataEmFormatoInvalido(String dataInvalida) {
    verificaPeriodoInvalido(criaFiltroTexto(dataInvalida, "2026-12-01", null));
    verificaPeriodoInvalido(criaFiltroTexto("2026-01-01", dataInvalida, null));
  }

  private void verificaPeriodoInvalido(ProdutosMaisVendidosFilterRequest filtro) {
    assertThatThrownBy(() -> relatorioVendasService.buscaProdutosMaisVendidos(filtro))
        .isInstanceOfSatisfying(
            APIException.class,
            ex -> {
              assertThat(ex.getStatusException()).isEqualTo(HttpStatus.BAD_REQUEST);
              assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PERIODO_INVALIDO);
            });
    verifyNoInteractions(pedidoRepository);
  }

  private void verificaLimiteInvalido(ProdutosMaisVendidosFilterRequest filtro) {
    assertThatThrownBy(() -> relatorioVendasService.buscaProdutosMaisVendidos(filtro))
        .isInstanceOfSatisfying(
            APIException.class,
            ex -> {
              assertThat(ex.getStatusException()).isEqualTo(HttpStatus.BAD_REQUEST);
              assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.LIMITE_INVALIDO);
              assertThat(ex.getArgs()).containsExactly(1, 100);
            });
    verifyNoInteractions(pedidoRepository);
  }

  private ProdutosMaisVendidosFilterRequest criaFiltro(
      LocalDate dataInicio, LocalDate dataFim, Integer limite) {
    return criaFiltroTexto(
        dataInicio != null ? dataInicio.toString() : null,
        dataFim != null ? dataFim.toString() : null,
        limite != null ? limite.toString() : null);
  }

  private ProdutosMaisVendidosFilterRequest criaFiltroTexto(
      String dataInicio, String dataFim, String limite) {
    ProdutosMaisVendidosFilterRequest filtro = new ProdutosMaisVendidosFilterRequest();
    filtro.setDataInicio(dataInicio);
    filtro.setDataFim(dataFim);
    filtro.setLimite(limite);
    return filtro;
  }
}
