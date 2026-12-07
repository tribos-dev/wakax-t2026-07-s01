package br.com.wakax.wakax_ecommerce.cliente.application.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.wakax.wakax_ecommerce.cliente.application.api.request.AtualizaClienteRequest;
import br.com.wakax.wakax_ecommerce.cliente.application.api.request.ClienteRequest;
import br.com.wakax.wakax_ecommerce.cliente.application.api.response.ClienteResponse;
import br.com.wakax.wakax_ecommerce.cliente.application.repository.ClienteRepository;
import br.com.wakax.wakax_ecommerce.cliente.domain.Cliente;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pessoa.domain.StatusPessoa;

@ExtendWith(MockitoExtension.class)
public class ClienteApplicationServiceTest {

  @Mock private ClienteRepository clienteRepository;

  @InjectMocks private ClienteApplicationService clienteApplicationService;

  private ClienteRequest umClienteRequestValido() {
    return ClienteDataHelper.criaClienteRequestValido();
  }

  private UUID idCliente;
  private Cliente cliente;

  @BeforeEach
  void setUp() {
    cliente = ClienteDataHelper.criaClienteValido();
    idCliente = cliente.getId();
  }

  @Test
  void deveBuscarTodosClientesComPaginacao() {
    Pageable pageable = PageRequest.of(0, 10);
    Cliente cliente = mock(Cliente.class);
    Page<Cliente> page = new PageImpl<>(List.of(cliente), pageable, 1);
    when(clienteRepository.buscarTodos(pageable)).thenReturn(page);
    Page<Cliente> response = clienteApplicationService.buscarTodosClientes(pageable);
    assertNotNull(response);
    assertEquals(1, response.getTotalElements());
    assertEquals(1, response.getContent().size());
    verify(clienteRepository, times(1)).buscarTodos(pageable);
  }

  @Test
  void deveRetornarListaVaziaQuandoNaoExistiremClientes() {
    Pageable pageable = PageRequest.of(0, 10);
    Page<Cliente> page = new PageImpl<>(List.of(), pageable, 0);
    when(clienteRepository.buscarTodos(pageable)).thenReturn(page);
    Page<Cliente> response = clienteApplicationService.buscarTodosClientes(pageable);
    assertNotNull(response);
    assertEquals(0, response.getTotalElements());
    assertEquals(0, response.getContent().size());
    verify(clienteRepository, times(1)).buscarTodos(pageable);
  }

  @Test
  @DisplayName("WX-17 Cenário 1: ativa cliente INATIVO, salva e retorna response")
  void ativarCliente_clienteInativo_ativaESalva() {
    UUID id = UUID.randomUUID();
    Cliente cliente = new Cliente(umClienteRequestValido());
    ReflectionTestUtils.setField(cliente.getPessoa(), "status", StatusPessoa.INATIVO);

    when(clienteRepository.buscaClientePorId(id)).thenReturn(cliente);

    ClienteResponse response = clienteApplicationService.ativarCliente(id);

    assertThat(cliente.getPessoa().getStatus()).isEqualTo(StatusPessoa.ATIVO);
    assertThat(cliente.getDataAtivacao()).isNotNull();
    verify(clienteRepository).salva(cliente);
    assertThat(response).isNotNull();
  }

  @Test
  @DisplayName("WX-17 Cenário 3: cliente inexistente propaga NOT_FOUND")
  void ativarCliente_clienteNaoExiste_propagaExcecao() {
    UUID id = UUID.randomUUID();
    when(clienteRepository.buscaClientePorId(id))
        .thenThrow(APIException.build(HttpStatus.NOT_FOUND, "Cliente não encontrado."));

    assertThatThrownBy(() -> clienteApplicationService.ativarCliente(id))
        .isInstanceOf(APIException.class);

    verify(clienteRepository, never()).salva(any());
  }

  @Test
  void deveAtualizarNomeETelefoneDoClienteComSucesso() {
    AtualizaClienteRequest request = ClienteDataHelper.criaAtualizaClienteRequestValido();
    String documentoOriginal = cliente.getPessoa().getCpfCnpj();
    StatusPessoa statusOriginal = cliente.getPessoa().getStatus();

    when(clienteRepository.buscaClientePorId(idCliente)).thenReturn(cliente);
    when(clienteRepository.salva(cliente)).thenReturn(cliente);

    ClienteResponse response = clienteApplicationService.atualizaCliente(idCliente, request);

    assertNotNull(response);
    assertEquals(request.getNome(), response.getNome());
    assertEquals(request.getTelefones(), cliente.getPessoa().getTelefones());
    assertEquals(request.getEmails(), cliente.getPessoa().getEmails());
    assertEquals(documentoOriginal, response.getDocumento());
    assertEquals(statusOriginal, response.getStatusPessoa());
    assertNotNull(response.getDataEdicao());

    verify(clienteRepository).buscaClientePorId(idCliente);
    verify(clienteRepository).salva(cliente);
  }

  @Test
  void deveIncluirNovoEnderecoNaListaDoCliente() {
    AtualizaClienteRequest request = ClienteDataHelper.criaAtualizaClienteRequestValido();

    when(clienteRepository.buscaClientePorId(idCliente)).thenReturn(cliente);
    when(clienteRepository.salva(cliente)).thenReturn(cliente);

    ClienteResponse response = clienteApplicationService.atualizaCliente(idCliente, request);

    assertEquals(1, response.getEnderecos().size());
    assertEquals(request.getEnderecos().get(0).getCep(), response.getEnderecos().get(0).getCep());
    assertEquals(1, cliente.getPessoa().getEnderecos().size());
  }

  @Test
  void deveLancarExcecaoAoAtualizarClienteInexistente() {
    AtualizaClienteRequest request = ClienteDataHelper.criaAtualizaClienteRequestValido();
    when(clienteRepository.buscaClientePorId(idCliente))
        .thenThrow(new APIException(HttpStatus.NOT_FOUND, ErrorCode.CLIENTE_NAO_ENCONTRADO));

    APIException exception =
        assertThrows(
            APIException.class,
            () -> clienteApplicationService.atualizaCliente(idCliente, request));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusException());
    assertEquals(ErrorCode.CLIENTE_NAO_ENCONTRADO, exception.getErrorCode());

    verify(clienteRepository).buscaClientePorId(idCliente);
    verify(clienteRepository, never()).salva(any());
  }

  @Test
  @DisplayName("WX-26 Cenário 1: desativa cliente ATIVO, salva e retorna response")
  void desativarCliente_clienteAtivo_desativaESalva() {
    UUID id = UUID.randomUUID();
    Cliente cliente = new Cliente(umClienteRequestValido());

    when(clienteRepository.buscaClientePorId(id)).thenReturn(cliente);

    ClienteResponse response = clienteApplicationService.desativarCliente(id);

    assertThat(cliente.getPessoa().getStatus()).isEqualTo(StatusPessoa.INATIVO);
    assertThat(cliente.getDataDesativacao()).isNotNull();
    verify(clienteRepository).salva(cliente);
    assertThat(response).isNotNull();
  }

  @Test
  @DisplayName("WX-26 Cenário 3: cliente inexistente propaga NOT_FOUND")
  void desativarCliente_clienteNaoExiste_propagaExcecao() {
    UUID id = UUID.randomUUID();
    when(clienteRepository.buscaClientePorId(id))
        .thenThrow(APIException.build(HttpStatus.NOT_FOUND, "Cliente não encontrado."));

    assertThatThrownBy(() -> clienteApplicationService.desativarCliente(id))
        .isInstanceOf(APIException.class);

    verify(clienteRepository, never()).salva(any());
  }

  @Test
  @DisplayName("Cenário 1: busca por CPF retorna cliente correspondente")
  void buscaClientePorCriterios_porCpf_retornaCliente() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Cliente> page = new PageImpl<>(List.of(cliente), pageable, 1);
    when(clienteRepository.buscaComFiltros(null, null, "123.456.789-00", pageable))
        .thenReturn(page);

    Page<Cliente> resultado =
        clienteApplicationService.buscaClientePorCriterios(null, null, "123.456.789-00", pageable);

    assertNotNull(resultado);
    assertEquals(1, resultado.getTotalElements());
    verify(clienteRepository).buscaComFiltros(null, null, "123.456.789-00", pageable);
  }

  @Test
  @DisplayName("Cenário 2: busca por e-mail retorna cliente correspondente")
  void buscaClientePorCriterios_porEmail_retornaCliente() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Cliente> page = new PageImpl<>(List.of(cliente), pageable, 1);
    when(clienteRepository.buscaComFiltros(null, "joao@teste.com", null, pageable))
        .thenReturn(page);

    Page<Cliente> resultado =
        clienteApplicationService.buscaClientePorCriterios(null, "joao@teste.com", null, pageable);

    assertNotNull(resultado);
    assertEquals(1, resultado.getTotalElements());
    verify(clienteRepository).buscaComFiltros(null, "joao@teste.com", null, pageable);
  }

  @Test
  @DisplayName("Cenário 3: busca por nome parcial retorna clientes compatíveis")
  void buscaClientePorCriterios_porNomeParcial_retornaClientes() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Cliente> page = new PageImpl<>(List.of(cliente), pageable, 1);
    when(clienteRepository.buscaComFiltros("João", null, null, pageable)).thenReturn(page);

    Page<Cliente> resultado =
        clienteApplicationService.buscaClientePorCriterios("João", null, null, pageable);

    assertNotNull(resultado);
    assertEquals(1, resultado.getTotalElements());
    verify(clienteRepository).buscaComFiltros("João", null, null, pageable);
  }

  @Test
  @DisplayName("Cenário 4: busca com múltiplos critérios aplica AND")
  void buscaClientePorCriterios_multiplos_criterios_retornaClientes() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Cliente> page = new PageImpl<>(List.of(cliente), pageable, 1);
    when(clienteRepository.buscaComFiltros("João", "joao@teste.com", null, pageable))
        .thenReturn(page);

    Page<Cliente> resultado =
        clienteApplicationService.buscaClientePorCriterios(
            "João", "joao@teste.com", null, pageable);

    assertNotNull(resultado);
    assertEquals(1, resultado.getTotalElements());
    verify(clienteRepository).buscaComFiltros("João", "joao@teste.com", null, pageable);
  }

  @Test
  @DisplayName("Cenário 5: busca sem critérios lança exceção de validação")
  void buscaClientePorCriterios_semCriterios_lancaExcecao() {
    PageRequest pageable = PageRequest.of(0, 10);

    APIException exception =
        assertThrows(
            APIException.class,
            () -> clienteApplicationService.buscaClientePorCriterios(null, null, null, pageable));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusException());
    assertEquals(ErrorCode.CRITERIO_NAO_INFORMADO, exception.getErrorCode());
    verify(clienteRepository, never()).buscaComFiltros(any(), any(), any(), any());
  }

  @Test
  @DisplayName("Cenário 6: busca sem resultados retorna página vazia")
  void buscaClientePorCriterios_semResultados_retornaPaginaVazia() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Cliente> page = new PageImpl<>(List.of(), pageable, 0);
    when(clienteRepository.buscaComFiltros("inexistente", null, null, pageable)).thenReturn(page);

    Page<Cliente> resultado =
        clienteApplicationService.buscaClientePorCriterios("inexistente", null, null, pageable);

    assertNotNull(resultado);
    assertEquals(0, resultado.getTotalElements());
    assertTrue(resultado.getContent().isEmpty());
    verify(clienteRepository).buscaComFiltros("inexistente", null, null, pageable);
  }
}
