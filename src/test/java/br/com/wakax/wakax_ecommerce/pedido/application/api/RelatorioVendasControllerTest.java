package br.com.wakax.wakax_ecommerce.pedido.application.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;

import br.com.wakax.wakax_ecommerce.auth.credencial.application.service.CredencialService;
import br.com.wakax.wakax_ecommerce.auth.security.service.AutenticacaoSecurityService;
import br.com.wakax.wakax_ecommerce.auth.security.service.TokenService;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.handler.MessageUtil;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.ProdutosMaisVendidosFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.ProdutoMaisVendidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.repository.ProdutoMaisVendidoResumo;
import br.com.wakax.wakax_ecommerce.pedido.application.service.RelatorioVendasService;

@WebMvcTest(RelatorioVendasController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(MessageUtil.class)
class RelatorioVendasControllerTest {

  private static final String URL = "/relatorios/vendas/produtos-mais-vendidos";

  @Autowired private MockMvc mockMvc;

  @MockBean private TokenService tokenService;
  @MockBean private CredencialService credencialService;
  @MockBean private AutenticacaoSecurityService autenticacaoSecurityService;

  @MockBean private RelatorioVendasService relatorioVendasService;

  @Test
  @DisplayName("Preenche o filtro com dataInicio, dataFim e limite e devolve o ranking em JSON")
  void devePreencherFiltroEDevolverRanking() throws Exception {
    UUID idProduto = UUID.randomUUID();
    List<ProdutoMaisVendidoResponse> ranking =
        List.of(
            new ProdutoMaisVendidoResponse(
                new ProdutoMaisVendidoResumo(
                    idProduto, "Cabo HDMI", 26L, new BigDecimal("650.00"))));
    when(relatorioVendasService.buscaProdutosMaisVendidos(any())).thenReturn(ranking);

    mockMvc
        .perform(
            get(URL)
                .param("dataInicio", "2026-01-01")
                .param("dataFim", "2026-12-01")
                .param("limite", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].idProduto").value(idProduto.toString()))
        .andExpect(jsonPath("$[0].descricao").value("Cabo HDMI"))
        .andExpect(jsonPath("$[0].quantidadeVendida").value(26))
        .andExpect(jsonPath("$[0].receitaBruta").value(650.00));

    ArgumentCaptor<ProdutosMaisVendidosFilterRequest> filtroCaptor =
        ArgumentCaptor.forClass(ProdutosMaisVendidosFilterRequest.class);
    verify(relatorioVendasService).buscaProdutosMaisVendidos(filtroCaptor.capture());
    assertEquals("2026-01-01", filtroCaptor.getValue().getDataInicio());
    assertEquals("2026-12-01", filtroCaptor.getValue().getDataFim());
    assertEquals("5", filtroCaptor.getValue().getLimite());
  }

  @Test
  @DisplayName(
      "Sem o parâmetro limite, o filtro chega ao service com limite nulo (padrão no service)")
  void deveEnviarLimiteNuloQuandoNaoInformado() throws Exception {
    when(relatorioVendasService.buscaProdutosMaisVendidos(any())).thenReturn(List.of());

    mockMvc
        .perform(get(URL).param("dataInicio", "2026-01-01").param("dataFim", "2026-12-01"))
        .andExpect(status().isOk());

    ArgumentCaptor<ProdutosMaisVendidosFilterRequest> filtroCaptor =
        ArgumentCaptor.forClass(ProdutosMaisVendidosFilterRequest.class);
    verify(relatorioVendasService).buscaProdutosMaisVendidos(filtroCaptor.capture());
    assertNull(filtroCaptor.getValue().getLimite());
  }

  @Test
  @DisplayName("Cenário 3: sem vendas no período responde 200 com lista vazia")
  void deveRetornarOkComListaVazia() throws Exception {
    when(relatorioVendasService.buscaProdutosMaisVendidos(any())).thenReturn(List.of());

    mockMvc
        .perform(get(URL).param("dataInicio", "2026-01-01").param("dataFim", "2026-01-31"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray())
        .andExpect(jsonPath("$").isEmpty());
  }

  @Test
  @DisplayName("Período inválido vindo do service responde 400 com a mensagem de PERIODO_INVALIDO")
  void deveRetornarBadRequestQuandoServiceRejeitaPeriodo() throws Exception {
    when(relatorioVendasService.buscaProdutosMaisVendidos(any()))
        .thenThrow(new APIException(HttpStatus.BAD_REQUEST, ErrorCode.PERIODO_INVALIDO));

    mockMvc
        .perform(get(URL).param("dataInicio", "2026-12-02").param("dataFim", "2026-12-01"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value(
                    "Período inválido: informe dataInicio e dataFim (yyyy-MM-dd), com dataInicio menor ou igual a dataFim."));
  }

  @Test
  @DisplayName("Limite inválido vindo do service responde 400 com a mensagem de LIMITE_INVALIDO")
  void deveRetornarBadRequestQuandoServiceRejeitaLimite() throws Exception {
    when(relatorioVendasService.buscaProdutosMaisVendidos(any()))
        .thenThrow(new APIException(HttpStatus.BAD_REQUEST, ErrorCode.LIMITE_INVALIDO, 1, 100));

    mockMvc
        .perform(
            get(URL)
                .param("dataInicio", "2026-01-01")
                .param("dataFim", "2026-12-01")
                .param("limite", "101"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Limite inválido: informe um valor entre 1 e 100."));
  }
}
