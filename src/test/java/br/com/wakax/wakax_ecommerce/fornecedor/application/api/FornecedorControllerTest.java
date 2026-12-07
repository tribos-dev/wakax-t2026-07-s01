package br.com.wakax.wakax_ecommerce.fornecedor.application.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.wakax.wakax_ecommerce.auth.credencial.application.service.CredencialService;
import br.com.wakax.wakax_ecommerce.auth.security.service.AutenticacaoSecurityService;
import br.com.wakax.wakax_ecommerce.auth.security.service.TokenService;
import br.com.wakax.wakax_ecommerce.fornecedor.application.api.request.FornecedorAlteracaoRequest;
import br.com.wakax.wakax_ecommerce.fornecedor.application.api.request.FornecedorRequest;
import br.com.wakax.wakax_ecommerce.fornecedor.application.api.response.FornecedorAlteracaoResponse;
import br.com.wakax.wakax_ecommerce.fornecedor.application.api.response.FornecedorResponse;
import br.com.wakax.wakax_ecommerce.fornecedor.application.service.FornecedorDataHelper;
import br.com.wakax.wakax_ecommerce.fornecedor.application.service.FornecedorService;
import br.com.wakax.wakax_ecommerce.fornecedor.domain.Fornecedor;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.handler.MessageUtil;
import br.com.wakax.wakax_ecommerce.pessoa.domain.Endereco;

@WebMvcTest(FornecedorController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(MessageUtil.class)
class FornecedorControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockBean private FornecedorService fornecedorService;
  @MockBean private TokenService tokenService;
  @MockBean private CredencialService credencialService;
  @MockBean private AutenticacaoSecurityService autenticacaoSecurityService;

  @Test
  void deveCadastrarFornecedorAtivoSemDataReativacaoNaResposta() throws Exception {
    Endereco endereco =
        Endereco.builder()
            .logradouro("Rua das Flores")
            .numero("123")
            .complemento("Sala 45")
            .bairro("Centro")
            .cidade("São Paulo")
            .estado("SP")
            .cep("01234-567")
            .principal(true)
            .build();
    FornecedorRequest request =
        new FornecedorRequest(
            "Empresa ABC Ltda",
            "12.345.678/0001-90",
            List.of("contato@empresa.com.br"),
            List.of("(11) 99999-9999"),
            List.of(endereco),
            "123456789",
            "Empresa ABC Ltda",
            "ABC");
    Fornecedor fornecedor = FornecedorDataHelper.criarFornecedorAtivo();
    FornecedorResponse response = new FornecedorResponse(fornecedor);

    when(fornecedorService.cadastraFornecedor(any(FornecedorRequest.class))).thenReturn(response);

    mockMvc
        .perform(
            post("/fornecedor")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(fornecedor.getId().toString()))
        .andExpect(jsonPath("$.status").value("ATIVO"))
        .andExpect(jsonPath("$.dataReativacao").doesNotExist());

    verify(fornecedorService).cadastraFornecedor(any(FornecedorRequest.class));
  }

  @Test
  void deveAlterarDadosFornecedorComSucesso() throws Exception {
    Fornecedor fornecedor = FornecedorDataHelper.criarFornecedorAtivo();
    UUID idFornecedor = fornecedor.getId();
    FornecedorAlteracaoRequest request =
        FornecedorDataHelper.criarRequestAlteracaoRazaoSocialENomeFantasia();

    fornecedor.alterarDadosFornecedor(
        FornecedorDataHelper.criarRequestAlteracaoRazaoSocialENomeFantasia());
    FornecedorAlteracaoResponse response = new FornecedorAlteracaoResponse(fornecedor);

    when(fornecedorService.alterarDadosFornecedor(eq(idFornecedor), any())).thenReturn(response);

    mockMvc
        .perform(
            patch("/fornecedor/{idFornecedor}", idFornecedor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(idFornecedor.toString()))
        .andExpect(jsonPath("$.razaoSocial").value("Nova Razao Social"))
        .andExpect(jsonPath("$.nomeFantasia").value("Nova Fantasia"))
        .andExpect(jsonPath("$.documento").value(fornecedor.getDocumento()));

    verify(fornecedorService)
        .alterarDadosFornecedor(eq(idFornecedor), any(FornecedorAlteracaoRequest.class));
  }

  @Test
  void deveRetornarBadRequestQuandoEmailInvalidoNaAlteracao() throws Exception {
    UUID idFornecedor = UUID.randomUUID();
    FornecedorAlteracaoRequest request =
        FornecedorDataHelper.criarRequestAlteracao(
            null, List.of("email-invalido"), null, null, null, null, null);

    mockMvc
        .perform(
            patch("/fornecedor/{idFornecedor}", idFornecedor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$['emails[0]']").value("E-mail inválido."));

    verify(fornecedorService, never()).alterarDadosFornecedor(any(), any());
  }

  @Test
  void deveRetornarBadRequestQuandoRazaoSocialExcedeTamanho() throws Exception {
    UUID idFornecedor = UUID.randomUUID();
    FornecedorAlteracaoRequest request =
        FornecedorDataHelper.criarRequestAlteracao(
            null, null, null, null, null, "R".repeat(101), null);

    mockMvc
        .perform(
            patch("/fornecedor/{idFornecedor}", idFornecedor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.razaoSocial").value("Razão social deve ter no máximo 100 caracteres."));

    verify(fornecedorService, never()).alterarDadosFornecedor(any(), any());
  }

  @Test
  void deveRetornarNotFoundQuandoFornecedorNaoExisteNaAlteracao() throws Exception {
    UUID idFornecedor = UUID.randomUUID();
    FornecedorAlteracaoRequest request =
        FornecedorDataHelper.criarRequestAlteracaoRazaoSocialENomeFantasia();

    when(fornecedorService.alterarDadosFornecedor(eq(idFornecedor), any()))
        .thenThrow(
            new APIException(
                HttpStatus.NOT_FOUND, ErrorCode.FORNECEDOR_NAO_ENCONTRADO, idFornecedor));

    mockMvc
        .perform(
            patch("/fornecedor/{idFornecedor}", idFornecedor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(
            jsonPath("$.message")
                .value("Fornecedor com ID " + idFornecedor + " não foi encontrado."));

    verify(fornecedorService)
        .alterarDadosFornecedor(eq(idFornecedor), any(FornecedorAlteracaoRequest.class));
  }

  @Test
  void deveAtivarFornecedorComSucesso() throws Exception {
    Fornecedor fornecedor = FornecedorDataHelper.criarFornecedorInativo();
    UUID idFornecedor = fornecedor.getId();
    fornecedor.reativar();
    FornecedorResponse response = new FornecedorResponse(fornecedor);

    when(fornecedorService.ativarFornecedor(idFornecedor)).thenReturn(response);

    mockMvc
        .perform(patch("/fornecedor/{idFornecedor}/ativar", idFornecedor))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(idFornecedor.toString()))
        .andExpect(jsonPath("$.status").value("ATIVO"))
        .andExpect(jsonPath("$.dataReativacao").exists())
        .andExpect(jsonPath("$.razaoSocial").value(fornecedor.getRazaoSocial()))
        .andExpect(jsonPath("$.documento").value(fornecedor.getDocumento()));

    verify(fornecedorService).ativarFornecedor(idFornecedor);
  }

  @Test
  void deveRetornarNotFoundQuandoFornecedorNaoExisteAoAtivar() throws Exception {
    UUID idFornecedor = UUID.randomUUID();

    when(fornecedorService.ativarFornecedor(idFornecedor))
        .thenThrow(
            new APIException(
                HttpStatus.NOT_FOUND, ErrorCode.FORNECEDOR_NAO_ENCONTRADO, idFornecedor));

    mockMvc
        .perform(patch("/fornecedor/{idFornecedor}/ativar", idFornecedor))
        .andExpect(status().isNotFound())
        .andExpect(
            jsonPath("$.message")
                .value("Fornecedor com ID " + idFornecedor + " não foi encontrado."));

    verify(fornecedorService).ativarFornecedor(idFornecedor);
  }

  @Test
  void deveRetornarConflictQuandoFornecedorJaEstaAtivo() throws Exception {
    UUID idFornecedor = UUID.randomUUID();

    when(fornecedorService.ativarFornecedor(idFornecedor))
        .thenThrow(
            new APIException(HttpStatus.CONFLICT, ErrorCode.FORNECEDOR_JA_ATIVO, idFornecedor));

    mockMvc
        .perform(patch("/fornecedor/{idFornecedor}/ativar", idFornecedor))
        .andExpect(status().isConflict())
        .andExpect(
            jsonPath("$.message").value("Fornecedor com ID " + idFornecedor + " já está ativo."));

    verify(fornecedorService).ativarFornecedor(idFornecedor);
  }
}
