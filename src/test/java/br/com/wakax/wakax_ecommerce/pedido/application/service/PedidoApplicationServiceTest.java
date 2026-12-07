package br.com.wakax.wakax_ecommerce.pedido.application.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;

import br.com.wakax.wakax_ecommerce.carrinho.application.repository.CarrinhoRepository;
import br.com.wakax.wakax_ecommerce.carrinho.domain.Carrinho;
import br.com.wakax.wakax_ecommerce.carrinho.domain.ItemCarrinho;
import br.com.wakax.wakax_ecommerce.cliente.domain.Cliente;
import br.com.wakax.wakax_ecommerce.estoque.application.service.EstoqueService;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pagamento.application.repository.PagamentoRepository;
import br.com.wakax.wakax_ecommerce.pagamento.domain.Pagamento;
import br.com.wakax.wakax_ecommerce.pagamento.domain.StatusPagamento;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.EnderecoUpdateRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.PedidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.repository.PedidoRepository;
import br.com.wakax.wakax_ecommerce.pedido.domain.FormaPagamento;
import br.com.wakax.wakax_ecommerce.pedido.domain.ItemPedido;
import br.com.wakax.wakax_ecommerce.pedido.domain.Pedido;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;
import br.com.wakax.wakax_ecommerce.pessoa.domain.Endereco;
import br.com.wakax.wakax_ecommerce.pessoa.domain.Pessoa;
import br.com.wakax.wakax_ecommerce.pessoa.domain.StatusPessoa;
import br.com.wakax.wakax_ecommerce.produto.domain.Preco;
import br.com.wakax.wakax_ecommerce.produto.domain.Produto;

@ExtendWith(MockitoExtension.class)
class PedidoApplicationServiceTest {

  @Mock private PedidoRepository pedidoRepository;

  @Mock private CarrinhoRepository carrinhoRepository;

  @Mock private EstoqueService estoqueService;
  @Mock private PagamentoRepository pagamentoRepository;

  @InjectMocks private PedidoApplicationService applicationService;

  @Test
  void deveCadastrarPedidoComSucesso() {
    UUID idCarrinho = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    PedidoRequest request = mock(PedidoRequest.class);
    when(request.getIdCarrinho()).thenReturn(idCarrinho);
    when(request.getFormaPagamento()).thenReturn(FormaPagamento.CARTAO_CREDITO);

    Carrinho carrinho = mock(Carrinho.class);
    Cliente cliente = mock(Cliente.class);
    Pessoa pessoa = mock(Pessoa.class);
    Endereco endereco = mock(Endereco.class);

    Produto produto = mock(Produto.class);
    Preco preco = mock(Preco.class);
    ItemCarrinho itemCarrinho = mock(ItemCarrinho.class);

    when(carrinho.getCliente()).thenReturn(cliente);
    when(cliente.getId()).thenReturn(idCliente);
    when(cliente.getPessoa()).thenReturn(pessoa);
    when(pessoa.getStatus()).thenReturn(StatusPessoa.ATIVO);
    when(pessoa.getNome()).thenReturn("Cliente Teste");
    when(pessoa.getEnderecos()).thenReturn(List.of(endereco));
    when(carrinho.getItensCarrinho()).thenReturn(List.of(itemCarrinho));

    when(itemCarrinho.getProduto()).thenReturn(produto);
    when(itemCarrinho.getQuantidade()).thenReturn(2);
    when(produto.getPrecos()).thenReturn(List.of(preco));
    when(preco.getValor()).thenReturn(new BigDecimal("50.00"));

    when(carrinhoRepository.buscaCarrinhoPorId(idCarrinho)).thenReturn(carrinho);

    when(pedidoRepository.salva(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

    PedidoResponse response = applicationService.cadastraPedido(request);

    assertNotNull(response);
    assertEquals(idCliente, response.getClienteId());
    assertEquals(new BigDecimal("100.00"), response.getValorTotal());

    verify(carrinhoRepository).buscaCarrinhoPorId(idCarrinho);
    verify(pedidoRepository).salva(any(Pedido.class));
    verifyNoMoreInteractions(carrinhoRepository, pedidoRepository);
  }

  @Test
  void deveLancarExcecaoAoCadastrarQuandoCarrinhoNaoExiste() {
    UUID idCarrinho = UUID.randomUUID();

    PedidoRequest request = mock(PedidoRequest.class);
    when(request.getIdCarrinho()).thenReturn(idCarrinho);

    when(carrinhoRepository.buscaCarrinhoPorId(idCarrinho))
        .thenThrow(new APIException(null, ErrorCode.CARRINHO_NAO_ENCONTRADO));

    APIException ex =
        assertThrows(APIException.class, () -> applicationService.cadastraPedido(request));
    assertEquals(ErrorCode.CARRINHO_NAO_ENCONTRADO, ex.getErrorCode());

    verify(carrinhoRepository, times(1)).buscaCarrinhoPorId(idCarrinho);
    verify(pedidoRepository, never()).salva(any());
  }

  @Test
  void deveBuscarPedidoPorIdComSucesso() {
    UUID idPedido = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    Cliente cliente = mock(Cliente.class);
    Pessoa pessoa = mock(Pessoa.class);
    Endereco endereco = mock(Endereco.class);
    when(cliente.getId()).thenReturn(idCliente);
    when(cliente.getPessoa()).thenReturn(pessoa);
    when(pessoa.getNome()).thenReturn("Cliente Teste");

    Pedido pedido =
        Pedido.builder()
            .id(idPedido)
            .cliente(cliente)
            .dataPedido(LocalDateTime.now())
            .itensPedido(List.of())
            .valorTotal(new BigDecimal("10.00"))
            .formaPagamento(FormaPagamento.CARTAO_DEBITO)
            .enderecoEntrega(endereco)
            .build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    PedidoResponse response = applicationService.buscaPedidoPorId(idPedido);

    assertNotNull(response);
    assertEquals(idPedido, response.getIdPedido());
    assertEquals(idCliente, response.getClienteId());
    assertEquals(new BigDecimal("10.00"), response.getValorTotal());

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verifyNoMoreInteractions(pedidoRepository);
    verifyNoInteractions(carrinhoRepository);
  }

  @Test
  void deveLancarExcecaoQuandoPedidoNaoExiste() {
    UUID idPedido = UUID.randomUUID();

    when(pedidoRepository.buscaPedidoPorId(idPedido))
        .thenThrow(new APIException(null, ErrorCode.PEDIDO_NAO_ENCONTRADO));

    APIException ex =
        assertThrows(APIException.class, () -> applicationService.buscaPedidoPorId(idPedido));
    assertEquals(ErrorCode.PEDIDO_NAO_ENCONTRADO, ex.getErrorCode());

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verifyNoMoreInteractions(pedidoRepository);
    verifyNoInteractions(carrinhoRepository);
  }

  @Test
  void cadastraPedido_deveRetornarResponseComIdEValoresCorretos() {
    UUID idCarrinho = UUID.randomUUID();
    UUID idPedido = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    PedidoRequest request = mock(PedidoRequest.class);
    when(request.getIdCarrinho()).thenReturn(idCarrinho);
    when(request.getFormaPagamento()).thenReturn(FormaPagamento.CARTAO_CREDITO);

    Carrinho carrinho = mock(Carrinho.class);
    Cliente cliente = mock(Cliente.class);
    Pessoa pessoa = mock(Pessoa.class);
    Endereco endereco = mock(Endereco.class);
    ItemCarrinho itemCarrinho = mock(ItemCarrinho.class);
    Produto produto = mock(Produto.class);
    Preco preco = mock(Preco.class);

    when(carrinho.getCliente()).thenReturn(cliente);
    when(cliente.getId()).thenReturn(idCliente);
    when(cliente.getPessoa()).thenReturn(pessoa);
    when(pessoa.getStatus()).thenReturn(StatusPessoa.ATIVO);
    when(pessoa.getNome()).thenReturn("Cliente Teste");
    when(pessoa.getEnderecos()).thenReturn(List.of(endereco));
    when(carrinho.getItensCarrinho()).thenReturn(List.of(itemCarrinho));

    when(itemCarrinho.getProduto()).thenReturn(produto);
    when(itemCarrinho.getQuantidade()).thenReturn(2);
    when(produto.getPrecos()).thenReturn(List.of(preco));
    when(preco.getValor()).thenReturn(new BigDecimal("50.00"));

    when(carrinhoRepository.buscaCarrinhoPorId(idCarrinho)).thenReturn(carrinho);
    when(pedidoRepository.salva(any(Pedido.class)))
        .thenAnswer(
            inv -> {
              Pedido p = inv.getArgument(0);
              p.setId(idPedido);
              return p;
            });

    PedidoResponse resp = applicationService.cadastraPedido(request);

    assertNotNull(resp);
    assertEquals(idPedido, resp.getIdPedido());
    assertEquals(idCliente, resp.getClienteId());
    assertEquals(new BigDecimal("100.00"), resp.getValorTotal());
    assertEquals(FormaPagamento.CARTAO_CREDITO, resp.getFormaPagamento());
    assertNotNull(resp.getEnderecoEntrega());

    verify(carrinhoRepository, times(1)).buscaCarrinhoPorId(idCarrinho);
    verify(pedidoRepository, times(1)).salva(any(Pedido.class));
    verifyNoMoreInteractions(carrinhoRepository, pedidoRepository);
  }

  @Test
  void buscaPedidoPorId_deveRetornarResponseMapeada() {
    UUID idPedido = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    Produto produto = mock(Produto.class);
    when(produto.getId()).thenReturn(UUID.randomUUID());
    when(produto.getDescricao()).thenReturn("Produto X");

    Endereco endereco = new Endereco();
    Pessoa pessoa = new Pessoa();
    pessoa.setNome("Fulano");
    pessoa.setEnderecos(List.of(endereco));

    Cliente cliente =
        Cliente.builder()
            .id(idCliente)
            .pessoa(pessoa)
            .dataCriacao(LocalDateTime.now())
            .dataEdicao(LocalDateTime.now())
            .build();

    ItemPedido item =
        ItemPedido.builder()
            .produto(produto)
            .quantidade(3)
            .valorUnitario(new BigDecimal("10.00"))
            .build();

    Pedido pedido =
        Pedido.builder()
            .id(idPedido)
            .cliente(cliente)
            .dataPedido(LocalDateTime.now())
            .status(StatusPedido.CRIADO)
            .itensPedido(List.of(item))
            .valorTotal(new BigDecimal("30.00"))
            .formaPagamento(FormaPagamento.PIX)
            .enderecoEntrega(endereco)
            .build();
    item.setPedido(pedido);

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    PedidoResponse resp = applicationService.buscaPedidoPorId(idPedido);

    assertNotNull(resp);
    assertEquals(idPedido, resp.getIdPedido());
    assertEquals(idCliente, resp.getClienteId());
    assertEquals("Fulano", resp.getNomeCliente());
    assertEquals(StatusPedido.CRIADO, resp.getStatus());
    assertEquals(new BigDecimal("30.00"), resp.getValorTotal());
    assertEquals(FormaPagamento.PIX, resp.getFormaPagamento());
    assertEquals(1, resp.getItensPedido().size());
    assertEquals(3, resp.getItensPedido().get(0).getQuantidade());

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verifyNoMoreInteractions(pedidoRepository);
    verifyNoInteractions(carrinhoRepository);
  }

  @Test
  void buscaPedidoPorId_devePropagarAPIExceptionQuandoNaoEncontrado() {
    UUID idPedido = UUID.randomUUID();
    when(pedidoRepository.buscaPedidoPorId(idPedido))
        .thenThrow(
            new APIException(
                org.springframework.http.HttpStatus.NOT_FOUND,
                ErrorCode.PEDIDO_NAO_ENCONTRADO,
                idPedido));

    APIException ex =
        assertThrows(APIException.class, () -> applicationService.buscaPedidoPorId(idPedido));
    assertEquals(ErrorCode.PEDIDO_NAO_ENCONTRADO, ex.getErrorCode());

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verifyNoMoreInteractions(pedidoRepository);
    verifyNoInteractions(carrinhoRepository);
  }

  @Test
  void deveAtualizarStatusDePagoParaEnviado() {
    UUID idPedido = UUID.randomUUID();
    UUID idProduto = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    Produto produto = mock(Produto.class);

    ItemPedido item =
        ItemPedido.builder()
            .produto(produto)
            .quantidade(2)
            .valorUnitario(new BigDecimal("10.00"))
            .build();

    Endereco endereco = new Endereco();
    Pessoa pessoa = new Pessoa();
    pessoa.setNome("Fulano");
    pessoa.setEnderecos(List.of(endereco));

    Cliente cliente =
        Cliente.builder()
            .id(idCliente)
            .pessoa(pessoa)
            .dataCriacao(LocalDateTime.now())
            .dataEdicao(LocalDateTime.now())
            .build();

    Pedido pedido =
        Pedido.builder()
            .id(idPedido)
            .cliente(cliente)
            .dataPedido(LocalDateTime.now())
            .dataAtualizacao(LocalDateTime.now())
            .status(StatusPedido.PAGO)
            .itensPedido(List.of(item))
            .valorTotal(new BigDecimal("20.00"))
            .formaPagamento(FormaPagamento.PIX)
            .enderecoEntrega(endereco)
            .build();
    item.setPedido(pedido);

    LocalDateTime dataAntes = pedido.getDataAtualizacao();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    applicationService.atualizarStatus(idPedido, StatusPedido.ENVIADO);

    assertEquals(StatusPedido.ENVIADO, pedido.getStatus());
    assertNotNull(pedido.getDataAtualizacao());
    assertTrue(
        pedido.getDataAtualizacao().isAfter(dataAntes)
            || pedido.getDataAtualizacao().isEqual(dataAntes));

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verify(estoqueService, never()).liberaReserva(any(), anyInt());
  }

  @Test
  void deveLancarExcecaoQuandoTransicaoInvalidaDeCriadoParaEntregue() {
    UUID idPedido = UUID.randomUUID();

    Endereco endereco = new Endereco();
    Pessoa pessoa = new Pessoa();
    pessoa.setNome("Fulano");
    pessoa.setEnderecos(List.of(endereco));

    Cliente cliente =
        Cliente.builder()
            .id(UUID.randomUUID())
            .pessoa(pessoa)
            .dataCriacao(LocalDateTime.now())
            .dataEdicao(LocalDateTime.now())
            .build();

    Pedido pedido =
        Pedido.builder()
            .id(idPedido)
            .cliente(cliente)
            .dataPedido(LocalDateTime.now())
            .dataAtualizacao(LocalDateTime.now())
            .status(StatusPedido.CRIADO)
            .itensPedido(List.of())
            .valorTotal(new BigDecimal("10.00"))
            .formaPagamento(FormaPagamento.PIX)
            .enderecoEntrega(endereco)
            .build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    APIException ex =
        assertThrows(
            APIException.class,
            () -> applicationService.atualizarStatus(idPedido, StatusPedido.ENTREGUE));

    assertEquals(ErrorCode.PEDIDO_TRANSICAO_INVALIDA, ex.getErrorCode());
    assertEquals(StatusPedido.CRIADO, pedido.getStatus());

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verify(estoqueService, never()).liberaReserva(any(), anyInt());
  }

  @ParameterizedTest
  @EnumSource(
      value = StatusPedido.class,
      names = {"CANCELADO", "ESTORNADO"})
  void deveLiberarEstoqueAoCancelarOuEstornarPedidoPago(StatusPedido novoStatus) {
    UUID idPedido = UUID.randomUUID();
    UUID idProduto = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    Produto produto = mock(Produto.class);
    when(produto.getId()).thenReturn(idProduto);

    ItemPedido item =
        ItemPedido.builder()
            .produto(produto)
            .quantidade(3)
            .valorUnitario(new BigDecimal("10.00"))
            .build();

    Endereco endereco = new Endereco();
    Pessoa pessoa = new Pessoa();
    pessoa.setNome("Fulano");
    pessoa.setEnderecos(List.of(endereco));

    Cliente cliente =
        Cliente.builder()
            .id(idCliente)
            .pessoa(pessoa)
            .dataCriacao(LocalDateTime.now())
            .dataEdicao(LocalDateTime.now())
            .build();

    Pedido pedido =
        Pedido.builder()
            .id(idPedido)
            .cliente(cliente)
            .dataPedido(LocalDateTime.now())
            .dataAtualizacao(LocalDateTime.now())
            .status(StatusPedido.PAGO)
            .itensPedido(List.of(item))
            .valorTotal(new BigDecimal("30.00"))
            .formaPagamento(FormaPagamento.PIX)
            .enderecoEntrega(endereco)
            .build();
    item.setPedido(pedido);

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    applicationService.atualizarStatus(idPedido, novoStatus);

    assertEquals(novoStatus, pedido.getStatus());

    verify(pedidoRepository, times(1)).buscaPedidoPorId(idPedido);
    verify(estoqueService, times(1)).liberaReserva(idProduto, 3);
  }

  // Teste BDD task WX-27
  private Pedido criaPedidoComEndereco(StatusPedido status) {
    Endereco enderecoAtual =
        Endereco.builder()
            .id(UUID.randomUUID())
            .logradouro("Rua Joaquim Nabuco")
            .numero("96")
            .bairro("Centro")
            .cidade("Salto")
            .estado("SP")
            .cep("13320-000")
            .build();

    Pessoa pessoa = new Pessoa();
    pessoa.setNome("Cliente Teste");
    pessoa.setEnderecos(List.of(enderecoAtual));
    enderecoAtual.setPessoa(pessoa);

    Cliente cliente =
        Cliente.builder()
            .id(UUID.randomUUID())
            .pessoa(pessoa)
            .dataCriacao(LocalDateTime.now())
            .dataEdicao(LocalDateTime.now())
            .build();

    return Pedido.builder()
        .id(UUID.randomUUID())
        .cliente(cliente)
        .dataPedido(LocalDateTime.now())
        .status(status)
        .itensPedido(List.of())
        .valorTotal(new BigDecimal("100.00"))
        .formaPagamento(FormaPagamento.PIX)
        .enderecoEntrega(enderecoAtual)
        .build();
  }

  // Cenario 1: Alterar endereco antes do envio
  @Test
  void deveAlterarEnderecoDeEntregaComSucesso() {
    Pedido pedido = criaPedidoComEndereco(StatusPedido.PAGO);
    UUID idPedido = pedido.getId();
    Endereco enderecoAntigo = pedido.getEnderecoEntrega();

    EnderecoUpdateRequest request =
        EnderecoUpdateRequest.builder()
            .logradouro("Rua Monsenhor Couto")
            .numero("96")
            .bairro("Centro")
            .cidade("Salto")
            .estado("SP")
            .cep("13320-000")
            .build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);
    when(pedidoRepository.salva(pedido)).thenReturn(pedido);

    applicationService.alteraEnderecoEntrega(idPedido, request);

    // novo endereco salvo
    Endereco enderecoNovo = pedido.getEnderecoEntrega();
    assertNotEquals(enderecoAntigo, enderecoNovo);
    assertEquals("Rua Monsenhor Couto", enderecoNovo.getLogradouro());
    assertEquals("96", enderecoNovo.getNumero());
    assertEquals(pedido.getCliente().getPessoa(), enderecoNovo.getPessoa());

    // o endereco antigo nao foi mutado (continua intacto, so a referencia trocou)
    assertEquals("Rua Joaquim Nabuco", enderecoAntigo.getLogradouro());

    verify(pedidoRepository, times(1)).salva(pedido);
  }

  // Cenario 2: Falha ao alterar pedido enviado
  @Test
  void deveLancarExcecaoAoAlterarEnderecoDePedidoJaEnviado() {
    Pedido pedido = criaPedidoComEndereco(StatusPedido.ENVIADO);
    UUID idPedido = pedido.getId();
    Endereco enderecoOriginal = pedido.getEnderecoEntrega();

    EnderecoUpdateRequest request =
        EnderecoUpdateRequest.builder()
            .logradouro("Tentativa Invalida")
            .numero("1")
            .bairro("Centro")
            .cidade("Salto")
            .estado("SP")
            .cep("13320-000")
            .build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    APIException exception =
        assertThrows(
            APIException.class, () -> applicationService.alteraEnderecoEntrega(idPedido, request));

    assertEquals(ErrorCode.PEDIDO_NAO_PERMITE_ALTERACAO_ENDERECO, exception.getErrorCode());

    // endereco original e mantido
    assertEquals(enderecoOriginal, pedido.getEnderecoEntrega());
    verify(pedidoRepository, never()).salva(any(Pedido.class));
  }

  // Cenario 3: Endereco incompleto
  @Test
  void deveFalharValidacaoQuandoEnderecoForIncompleto() {
    Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    EnderecoUpdateRequest enderecoIncompleto =
        EnderecoUpdateRequest.builder().logradouro("Rua Incompleta").numero("50").build();

    Set<ConstraintViolation<EnderecoUpdateRequest>> violacoes =
        validator.validate(enderecoIncompleto);

    // recebo erro de validacao
    assertFalse(violacoes.isEmpty());
    assertTrue(
        violacoes.stream()
            .anyMatch(violacao -> violacao.getPropertyPath().toString().equals("bairro")));
    assertTrue(
        violacoes.stream()
            .anyMatch(violacao -> violacao.getPropertyPath().toString().equals("cidade")));
    assertTrue(
        violacoes.stream()
            .anyMatch(violacao -> violacao.getPropertyPath().toString().equals("estado")));
    assertTrue(
        violacoes.stream()
            .anyMatch(violacao -> violacao.getPropertyPath().toString().equals("cep")));

    // um endereco completo nao deveria gerar violacao nenhuma
    EnderecoUpdateRequest enderecoCompleto =
        EnderecoUpdateRequest.builder()
            .logradouro("Rua Monsenhor Couto")
            .numero("96")
            .bairro("Centro")
            .cidade("Salto")
            .estado("SP")
            .cep("13320-000")
            .build();
    assertTrue(validator.validate(enderecoCompleto).isEmpty());
  }

  // Regra: pedido precisa existir
  @Test
  void deveLancarExcecaoAoAlterarEnderecoDePedidoInexistente() {
    UUID idPedido = UUID.randomUUID();
    EnderecoUpdateRequest request =
        EnderecoUpdateRequest.builder()
            .logradouro("Rua Qualquer")
            .numero("1")
            .bairro("Centro")
            .cidade("Salto")
            .estado("SP")
            .cep("13320-000")
            .build();

    when(pedidoRepository.buscaPedidoPorId(idPedido))
        .thenThrow(
            new APIException(
                org.springframework.http.HttpStatus.NOT_FOUND,
                ErrorCode.PEDIDO_NAO_ENCONTRADO,
                idPedido));

    APIException exception =
        assertThrows(
            APIException.class, () -> applicationService.alteraEnderecoEntrega(idPedido, request));

    assertEquals(ErrorCode.PEDIDO_NAO_ENCONTRADO, exception.getErrorCode());
    verify(pedidoRepository, never()).salva(any(Pedido.class));
  }

  @Test
  @DisplayName("WX-26 Cenário 2: cliente desativado não pode criar pedido")
  void cadastraPedido_clienteInativo_lancaConflict() {
    UUID idCarrinho = UUID.randomUUID();
    PedidoRequest request = mock(PedidoRequest.class);
    when(request.getIdCarrinho()).thenReturn(idCarrinho);

    Carrinho carrinho = mock(Carrinho.class);
    Cliente cliente = mock(Cliente.class);
    Pessoa pessoa = mock(Pessoa.class);

    when(carrinho.getCliente()).thenReturn(cliente);
    when(cliente.getPessoa()).thenReturn(pessoa);
    when(pessoa.getStatus()).thenReturn(StatusPessoa.INATIVO);
    when(carrinhoRepository.buscaCarrinhoPorId(idCarrinho)).thenReturn(carrinho);

    assertThatThrownBy(() -> applicationService.cadastraPedido(request))
        .isInstanceOf(APIException.class)
        .hasMessageContaining("inativo");

    verify(pedidoRepository, never()).salva(any());
  }

  @Test
  @DisplayName("WX-17 Cenário 2 (regressão): cliente reativado processa pedido normalmente")
  void cadastraPedido_clienteReativado_processaNormalmente() {
    UUID idCarrinho = UUID.randomUUID();
    UUID idCliente = UUID.randomUUID();

    PedidoRequest request = mock(PedidoRequest.class);
    when(request.getIdCarrinho()).thenReturn(idCarrinho);
    when(request.getFormaPagamento()).thenReturn(FormaPagamento.CARTAO_CREDITO);

    Carrinho carrinho = mock(Carrinho.class);
    Cliente cliente = mock(Cliente.class);
    Pessoa pessoa = mock(Pessoa.class);
    Endereco endereco = mock(Endereco.class);
    Produto produto = mock(Produto.class);
    Preco preco = mock(Preco.class);
    ItemCarrinho itemCarrinho = mock(ItemCarrinho.class);

    when(carrinho.getCliente()).thenReturn(cliente);
    when(cliente.getId()).thenReturn(idCliente);
    when(cliente.getPessoa()).thenReturn(pessoa);
    when(pessoa.getStatus()).thenReturn(StatusPessoa.ATIVO);
    when(pessoa.getNome()).thenReturn("Cliente Reativado");
    when(pessoa.getEnderecos()).thenReturn(List.of(endereco));
    when(carrinho.getItensCarrinho()).thenReturn(List.of(itemCarrinho));
    when(itemCarrinho.getProduto()).thenReturn(produto);
    when(itemCarrinho.getQuantidade()).thenReturn(1);
    when(produto.getPrecos()).thenReturn(List.of(preco));
    when(preco.getValor()).thenReturn(new BigDecimal("100.00"));
    when(carrinhoRepository.buscaCarrinhoPorId(idCarrinho)).thenReturn(carrinho);
    when(pedidoRepository.salva(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

    applicationService.cadastraPedido(request);

    verify(pedidoRepository).salva(any(Pedido.class));
  }

  @Test
  @DisplayName("WX-16 Cenário 1: Listar pedidos do cliente com sucesso")
  void buscaPedidoPorCliente() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "dataPedido"));

    UUID idCliente = UUID.randomUUID();
    PedidoFilterRequest filtro = new PedidoFilterRequest();
    Pedido pedido1 = criaPedidoComEndereco(StatusPedido.PAGO);
    Pedido pedido2 = criaPedidoComEndereco(StatusPedido.ENVIADO);
    Pedido pedido3 = criaPedidoComEndereco(StatusPedido.ENTREGUE);

    List<Pedido> pedidos = List.of(pedido1, pedido2, pedido3);

    Page<Pedido> pagina = new PageImpl(pedidos, pageable, pedidos.size());

    when(pedidoRepository.buscarPedidosPorClienteComFiltro(filtro.getStatus(), pageable, idCliente))
        .thenReturn(pagina);

    var result = applicationService.buscarTodosPedidosComFiltro(filtro, pageable, idCliente);

    verify(pedidoRepository, times(1))
        .buscarPedidosPorClienteComFiltro(filtro.getStatus(), pageable, idCliente);
    assertNotNull(result);
    assertEquals(result.getTotalElements(), pagina.getTotalElements());
  }

  @Test
  @DisplayName("WX-16 Cenário 2: Cliente sem pedidos")
  void buscaPedidoPorClienteRetornaListaVazia() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "dataPedido"));

    UUID idCliente = UUID.randomUUID();
    PedidoFilterRequest filtro = new PedidoFilterRequest();

    Page<Pedido> pagina = Page.empty(pageable);

    when(pedidoRepository.buscarPedidosPorClienteComFiltro(filtro.getStatus(), pageable, idCliente))
        .thenReturn(pagina);

    var result = applicationService.buscarTodosPedidosComFiltro(filtro, pageable, idCliente);

    verify(pedidoRepository, times(1))
        .buscarPedidosPorClienteComFiltro(filtro.getStatus(), pageable, idCliente);
    assertNotNull(result);
    assertEquals(result, pagina);
  }

  @Test
  @DisplayName("WX-16 Cenário 3: Visualizar diferentes status de pedidos - testa filtro por status")
  void buscaPedidoPorClienteComFiltroDeStatus() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "dataPedido"));

    UUID idCliente = UUID.randomUUID();
    PedidoFilterRequest filtro = new PedidoFilterRequest(StatusPedido.PAGO);
    Pedido pedido = criaPedidoComEndereco(StatusPedido.PAGO);

    List<Pedido> pedidos = List.of(pedido);

    Page<Pedido> pagina = new PageImpl(pedidos, pageable, pedidos.size());

    when(pedidoRepository.buscarPedidosPorClienteComFiltro(filtro.getStatus(), pageable, idCliente))
        .thenReturn(pagina);

    var result = applicationService.buscarTodosPedidosComFiltro(filtro, pageable, idCliente);

    verify(pedidoRepository, times(1))
        .buscarPedidosPorClienteComFiltro(filtro.getStatus(), pageable, idCliente);
    assertNotNull(result);
    assertEquals(result.getTotalElements(), pagina.getTotalElements());
  }

  @Test
  void deveCancelarPedidoLiberarEstoqueESalvar() {
    UUID idPedido = UUID.randomUUID();
    UUID idProduto = UUID.randomUUID();
    Produto produto = Produto.builder().id(idProduto).build();
    ItemPedido item = ItemPedido.builder().produto(produto).quantidade(2).build();
    Pedido pedido = Pedido.builder().status(StatusPedido.CRIADO).itensPedido(List.of(item)).build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    applicationService.cancelaPedido(idPedido, "Cliente desistiu");

    assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
    assertEquals("Cliente desistiu", pedido.getMotivoCancelamento());
    verify(estoqueService).liberaReserva(idProduto, 2);
    verify(pedidoRepository).salva(pedido);
  }

  @Test
  void naoDeveLiberarEstoqueQuandoPedidoNaoPuderSerCancelado() {
    UUID idPedido = UUID.randomUUID();
    Pedido pedido = Pedido.builder().status(StatusPedido.ENVIADO).build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);

    APIException erro =
        assertThrows(
            APIException.class,
            () -> applicationService.cancelaPedido(idPedido, "Cliente desistiu"));

    assertEquals(ErrorCode.PEDIDO_TRANSICAO_INVALIDA, erro.getErrorCode());
    verifyNoInteractions(estoqueService);
    verify(pedidoRepository, never()).salva(pedido);
  }

  @Test
  void deveLancarNotFoundAoCancelarPedidoInexistente() {
    UUID idPedido = UUID.randomUUID();

    when(pedidoRepository.buscaPedidoPorId(idPedido))
        .thenThrow(
            new APIException(HttpStatus.NOT_FOUND, ErrorCode.PEDIDO_NAO_ENCONTRADO, idPedido));

    APIException erro =
        assertThrows(
            APIException.class,
            () -> applicationService.cancelaPedido(idPedido, "Cliente desistiu"));

    assertEquals(HttpStatus.NOT_FOUND, erro.getStatusException());
    verifyNoInteractions(estoqueService);
  }

  @Test
  void deveEstornarPagamentoAoCancelarPedidoPago() {
    UUID idPedido = UUID.randomUUID();
    Pedido pedido = Pedido.builder().status(StatusPedido.PAGO).itensPedido(List.of()).build();
    Pagamento pagamento = Pagamento.builder().statusPagamento(StatusPagamento.PAGO).build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);
    when(pagamentoRepository.buscaPagamentoPorPedidoId(idPedido))
        .thenReturn(Optional.of(pagamento));

    applicationService.cancelaPedido(idPedido, "Cliente desistiu");

    assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
    assertEquals(StatusPagamento.ESTORNADO, pagamento.getStatusPagamento());
    assertEquals("Cliente desistiu", pagamento.getMotivoEstorno());
    verify(pagamentoRepository).salva(pagamento);
  }

  @Test
  void deveCancelarPagamentoAguardandoAoCancelarPedido() {
    UUID idPedido = UUID.randomUUID();
    Pedido pedido =
        Pedido.builder().status(StatusPedido.AGUARDANDO_PAGAMENTO).itensPedido(List.of()).build();
    Pagamento pagamento = Pagamento.builder().statusPagamento(StatusPagamento.AGUARDANDO).build();

    when(pedidoRepository.buscaPedidoPorId(idPedido)).thenReturn(pedido);
    when(pagamentoRepository.buscaPagamentoPorPedidoId(idPedido))
        .thenReturn(Optional.of(pagamento));

    applicationService.cancelaPedido(idPedido, "Cliente desistiu");

    assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
    assertEquals(StatusPagamento.FALHOU, pagamento.getStatusPagamento());
    assertEquals("Cliente desistiu", pagamento.getMotivoCancelamento());
    verify(pagamentoRepository).salva(pagamento);
  }
}
