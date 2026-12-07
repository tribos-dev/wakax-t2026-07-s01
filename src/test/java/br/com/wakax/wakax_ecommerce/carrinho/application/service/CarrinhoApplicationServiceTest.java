package br.com.wakax.wakax_ecommerce.carrinho.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;

import br.com.wakax.wakax_ecommerce.carrinho.api.request.CarrinhoPaginacaoRequest;
import br.com.wakax.wakax_ecommerce.carrinho.api.request.ItemCarrinhoRequest;
import br.com.wakax.wakax_ecommerce.carrinho.api.response.CarrinhoListPageResponse;
import br.com.wakax.wakax_ecommerce.carrinho.api.response.CarrinhoResponse;
import br.com.wakax.wakax_ecommerce.carrinho.application.factory.ProcessadorEstoqueFactory;
import br.com.wakax.wakax_ecommerce.carrinho.application.repository.CarrinhoRepository;
import br.com.wakax.wakax_ecommerce.carrinho.application.strategy.ProcessadorEstoque;
import br.com.wakax.wakax_ecommerce.carrinho.domain.Carrinho;
import br.com.wakax.wakax_ecommerce.carrinho.domain.ItemCarrinho;
import br.com.wakax.wakax_ecommerce.carrinho.domain.StatusCarrinho;
import br.com.wakax.wakax_ecommerce.cliente.application.repository.ClienteRepository;
import br.com.wakax.wakax_ecommerce.cliente.domain.Cliente;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.produto.application.repository.ProdutoRepository;
import br.com.wakax.wakax_ecommerce.produto.domain.Produto;

@ExtendWith(MockitoExtension.class)
class CarrinhoApplicationServiceTest {

  @InjectMocks CarrinhoApplicationService applicationService;

  @Mock CarrinhoRepository carrinhoRepository;

  @Mock ProdutoRepository produtoRepository;

  @Mock ClienteRepository clienteRepository;

  @Mock ProcessadorEstoqueFactory processadorEstoqueFactory;

  @Mock ProcessadorEstoque processadorEstoque;

  @Test
  void deveAdicionarItemAUmCarrinhoAtivo() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoVazio(cliente);
    Produto produto = CarrinhoDataHelper.criaProduto();
    ItemCarrinhoRequest itemCarrinhoRequest =
        CarrinhoDataHelper.criaItemCarrinhoRequest(produto.getId());

    when(clienteRepository.buscaClientePorId(cliente.getId())).thenReturn(cliente);
    when(carrinhoRepository.buscaCarrinhoAtivoDoCliente(cliente.getId()))
        .thenReturn(Optional.of(carrinho));
    when(produtoRepository.buscaProdutoPorId(produto.getId())).thenReturn(produto);
    when(carrinhoRepository.salva(carrinho)).thenReturn(carrinho);
    when(processadorEstoqueFactory.obterProcessador()).thenReturn(processadorEstoque);
    doNothing().when(processadorEstoque).aoAdicionarItem(any(Produto.class), anyInt());

    CarrinhoResponse carrinhoComItem =
        applicationService.adicionaItemNoCarrinho(cliente.getId(), itemCarrinhoRequest);

    assertEquals(carrinho.getId(), carrinhoComItem.getIdCarrinho());
    assertEquals(1, carrinhoComItem.getItensCarrinho().size());
    assertEquals(2, carrinhoComItem.getItensCarrinho().get(0).getQuantidade());

    verify(carrinhoRepository, times(1)).buscaCarrinhoAtivoDoCliente(cliente.getId());
    verify(produtoRepository, times(1)).buscaProdutoPorId(produto.getId());
    verify(carrinhoRepository, times(1)).salva(carrinho);
  }

  @Test
  void deveCriarNovoCarrinhoSeNaoExistirCarrinhoAtivo() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoVazio(cliente);
    int quantidadeOriginal = carrinho.getItensCarrinho().size();
    Produto produto = CarrinhoDataHelper.criaProduto();
    ItemCarrinhoRequest itemCarrinhoRequest =
        CarrinhoDataHelper.criaItemCarrinhoRequest(produto.getId());

    when(clienteRepository.buscaClientePorId(cliente.getId())).thenReturn(cliente);
    when(carrinhoRepository.buscaCarrinhoAtivoDoCliente(cliente.getId()))
        .thenReturn(Optional.empty());
    when(produtoRepository.buscaProdutoPorId(produto.getId())).thenReturn(produto);
    when(carrinhoRepository.salva(any(Carrinho.class))).thenReturn(carrinho);
    when(processadorEstoqueFactory.obterProcessador()).thenReturn(processadorEstoque);
    doNothing().when(processadorEstoque).aoAdicionarItem(any(Produto.class), anyInt());

    applicationService.adicionaItemNoCarrinho(cliente.getId(), itemCarrinhoRequest);

    verify(carrinhoRepository, times(1)).buscaCarrinhoAtivoDoCliente(cliente.getId());
    verify(produtoRepository, times(1)).buscaProdutoPorId(produto.getId());
    verify(carrinhoRepository, times(1)).salva(any(Carrinho.class));
  }

  @Test
  void deveRetornarCarrinhoPorId() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(cliente);

    when(clienteRepository.buscaClientePorId(cliente.getId())).thenReturn(cliente);
    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    CarrinhoResponse carrinhoBuscado =
        applicationService.buscaCarrinhoPorId(cliente.getId(), carrinho.getId());

    assertEquals(carrinho.getId(), carrinhoBuscado.getIdCarrinho());
    verify(clienteRepository, times(1)).buscaClientePorId(cliente.getId());
    verify(carrinhoRepository, times(1)).buscaCarrinhoPorId(carrinho.getId());
  }

  @Test
  void deveRetornarPaginaVaziaQuandoClienteNaoTemCarrinhos() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    CarrinhoPaginacaoRequest paginacaoRequest = new CarrinhoPaginacaoRequest();
    Pageable pageableEsperado = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "dataCriacao"));
    Page<Carrinho> paginaVazia = new PageImpl<>(Collections.emptyList(), pageableEsperado, 0);

    when(clienteRepository.buscaClientePorId(cliente.getId())).thenReturn(cliente);
    when(carrinhoRepository.buscaTodosCarrinhosDoCliente(cliente.getId(), pageableEsperado))
        .thenReturn(paginaVazia);

    CarrinhoListPageResponse resposta =
        applicationService.listaCarrinhosDoCliente(cliente.getId(), paginacaoRequest);

    assertEquals(0, resposta.getCarrinhos().size());
    assertEquals(0, resposta.getTotalElementos());
  }

  @Test
  void deveRetornarCarrinhosComDiferentesStatus() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho ativo =
        CarrinhoDataHelper.criaCarrinhoModular(cliente, LocalDateTime.now(), StatusCarrinho.ATIVO);
    Carrinho finalizado =
        CarrinhoDataHelper.criaCarrinhoModular(
            cliente, LocalDateTime.now().minusHours(3), StatusCarrinho.FINALIZADO);
    CarrinhoPaginacaoRequest paginacaoRequest = new CarrinhoPaginacaoRequest();
    Pageable pageableEsperado = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "dataCriacao"));
    Page<Carrinho> pagina = new PageImpl<>(List.of(ativo, finalizado), pageableEsperado, 2);

    when(clienteRepository.buscaClientePorId(cliente.getId())).thenReturn(cliente);
    when(carrinhoRepository.buscaTodosCarrinhosDoCliente(cliente.getId(), pageableEsperado))
        .thenReturn(pagina);

    CarrinhoListPageResponse resposta =
        applicationService.listaCarrinhosDoCliente(cliente.getId(), paginacaoRequest);

    assertEquals(StatusCarrinho.ATIVO, resposta.getCarrinhos().get(0).getStatusCarrinho());
    assertEquals(StatusCarrinho.FINALIZADO, resposta.getCarrinhos().get(1).getStatusCarrinho());
  }

  @Test
  void deveManterOrdemDeChegadaDoRepositorio() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho maisRecente =
        CarrinhoDataHelper.criaCarrinhoModular(cliente, LocalDateTime.now(), StatusCarrinho.ATIVO);
    Carrinho maisAntigo =
        CarrinhoDataHelper.criaCarrinhoModular(
            cliente, LocalDateTime.now().minusDays(5), StatusCarrinho.FINALIZADO);
    CarrinhoPaginacaoRequest paginacaoRequest = new CarrinhoPaginacaoRequest();
    Pageable pageableEsperado = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "dataCriacao"));
    Page<Carrinho> pagina = new PageImpl<>(List.of(maisRecente, maisAntigo), pageableEsperado, 2);

    when(clienteRepository.buscaClientePorId(cliente.getId())).thenReturn(cliente);
    when(carrinhoRepository.buscaTodosCarrinhosDoCliente(cliente.getId(), pageableEsperado))
        .thenReturn(pagina);

    CarrinhoListPageResponse resposta =
        applicationService.listaCarrinhosDoCliente(cliente.getId(), paginacaoRequest);

    assertEquals(maisRecente.getId(), resposta.getCarrinhos().get(0).getId());
    assertEquals(maisAntigo.getId(), resposta.getCarrinhos().get(1).getId());
  }

  @Test
  void deveRemoverUltimoItemEManterCarrinhoAtivoComTotalZero() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(cliente);
    UUID idItem = carrinho.getItensCarrinho().get(0).getId();

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);
    when(carrinhoRepository.salva(carrinho)).thenReturn(carrinho);
    when(processadorEstoqueFactory.obterProcessador()).thenReturn(processadorEstoque);
    ItemCarrinho itemRemovido = carrinho.getItensCarrinho().get(0);

    applicationService.removeItemDoCarrinho(cliente.getId(), carrinho.getId(), idItem);

    assertTrue(carrinho.getItensCarrinho().isEmpty());
    assertEquals(BigDecimal.ZERO, carrinho.calculaValorTotal());
    assertEquals(StatusCarrinho.ATIVO, carrinho.getStatusCarrinho());
    verify(carrinhoRepository).salva(carrinho);
    verify(processadorEstoque)
        .aoRemoverItem(itemRemovido.getProduto(), itemRemovido.getQuantidade());
  }

  @Test
  void deveLancarErroQuandoItemNaoExisteNoCarrinho() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(cliente);
    int quantidadeOriginal = carrinho.getItensCarrinho().size();
    UUID idItemInexistente = java.util.UUID.randomUUID();

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.removeItemDoCarrinho(
                    cliente.getId(), carrinho.getId(), idItemInexistente));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusException());
    assertEquals(ErrorCode.ITEM_CARRINHO_NAO_ENCONTRADO, exception.getErrorCode());
    assertEquals(quantidadeOriginal, carrinho.getItensCarrinho().size());
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }

  @Test
  void deveLancarErroAoRemoverItemDeCarrinhoFinalizado() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho =
        CarrinhoDataHelper.criaCarrinhoModular(
            cliente, LocalDateTime.now(), StatusCarrinho.FINALIZADO);

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.removeItemDoCarrinho(
                    cliente.getId(), carrinho.getId(), java.util.UUID.randomUUID()));

    assertEquals(HttpStatus.CONFLICT, exception.getStatusException());
    assertEquals(ErrorCode.CARRINHO_NAO_ATIVO, exception.getErrorCode());
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }

  @Test
  void deveRemoverItemERecalcularTotalSemOItemRemovido() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Produto produto = CarrinhoDataHelper.criaProduto();
    Carrinho carrinho =
        Carrinho.builder()
            .id(UUID.randomUUID())
            .cliente(cliente)
            .dataCriacao(LocalDateTime.now())
            .statusCarrinho(StatusCarrinho.ATIVO)
            .itensCarrinho(new ArrayList<>())
            .build();
    ItemCarrinho itemRemovido =
        ItemCarrinho.builder()
            .id(UUID.randomUUID())
            .carrinho(carrinho)
            .produto(produto)
            .quantidade(2)
            .build();
    ItemCarrinho itemMantido =
        ItemCarrinho.builder()
            .id(UUID.randomUUID())
            .carrinho(carrinho)
            .produto(produto)
            .quantidade(3)
            .build();
    carrinho.getItensCarrinho().add(itemRemovido);
    carrinho.getItensCarrinho().add(itemMantido);
    BigDecimal totalAntes = carrinho.calculaValorTotal();

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);
    when(carrinhoRepository.salva(carrinho)).thenReturn(carrinho);
    when(processadorEstoqueFactory.obterProcessador()).thenReturn(processadorEstoque);

    applicationService.removeItemDoCarrinho(
        cliente.getId(), carrinho.getId(), itemRemovido.getId());

    assertEquals(1, carrinho.getItensCarrinho().size());
    assertEquals(itemMantido.getId(), carrinho.getItensCarrinho().get(0).getId());
    BigDecimal totalEsperado = totalAntes.subtract(itemRemovido.getValorTotalDoItem());
    assertEquals(0, totalEsperado.compareTo(carrinho.calculaValorTotal()));
    verify(carrinhoRepository).salva(carrinho);
    verify(processadorEstoque)
        .aoRemoverItem(itemRemovido.getProduto(), itemRemovido.getQuantidade());
  }

  @Test
  void deveLancarItemNaoEncontradoAoRemoverItemDeCarrinhoDeOutroCliente() {
    Cliente dono = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(dono);
    UUID idItem = carrinho.getItensCarrinho().get(0).getId();
    UUID idOutroCliente = UUID.randomUUID();

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.removeItemDoCarrinho(idOutroCliente, carrinho.getId(), idItem));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusException());
    assertEquals(ErrorCode.ITEM_CARRINHO_NAO_ENCONTRADO, exception.getErrorCode());
    assertEquals(1, carrinho.getItensCarrinho().size());
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }

  @Test
  void deveAlterarQuantidadeDoItemERecalcularTotal() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(cliente);
    ItemCarrinho item = carrinho.getItensCarrinho().get(0);

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);
    when(carrinhoRepository.salva(carrinho)).thenReturn(carrinho);
    when(processadorEstoqueFactory.obterProcessador()).thenReturn(processadorEstoque);

    applicationService.alterarQuantidadeItemCarrinho(
        cliente.getId(),
        carrinho.getId(),
        item.getId(),
        CarrinhoDataHelper.criaAlterarQuantidadeRequest(5));

    assertEquals(5, item.getQuantidade());
    assertEquals(0, new BigDecimal("75000.00").compareTo(carrinho.calculaValorTotal()));
    verify(processadorEstoque).validaDisponibilidadeParaAlteracao(item.getProduto(), 2, 5);
    verify(processadorEstoque, never()).aoAlterarQuantidade(any(Produto.class), anyInt(), anyInt());
    verify(processadorEstoque, never()).aoAdicionarItem(any(Produto.class), anyInt());
    verify(carrinhoRepository).salva(carrinho);
  }

  @Test
  void deveLancarErroAoAlterarQuantidadeParaZero() {
    verificaErroDeQuantidadeInvalida(0);
  }

  @Test
  void deveLancarErroAoAlterarQuantidadeParaNegativa() {
    verificaErroDeQuantidadeInvalida(-1);
  }

  private void verificaErroDeQuantidadeInvalida(int quantidadeInvalida) {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(cliente);
    ItemCarrinho item = carrinho.getItensCarrinho().get(0);

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.alterarQuantidadeItemCarrinho(
                    cliente.getId(),
                    carrinho.getId(),
                    item.getId(),
                    CarrinhoDataHelper.criaAlterarQuantidadeRequest(quantidadeInvalida)));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusException());
    assertEquals(ErrorCode.ITEM_CARRINHO_QUANTIDADE_MENOR_QUE_UM, exception.getErrorCode());
    assertEquals(2, item.getQuantidade());
    verifyNoInteractions(processadorEstoqueFactory);
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }

  @Test
  void deveLancarErroQuandoEstoqueInsuficienteParaNovaQuantidade() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(cliente);
    ItemCarrinho item = carrinho.getItensCarrinho().get(0);

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);
    when(processadorEstoqueFactory.obterProcessador()).thenReturn(processadorEstoque);
    doThrow(new APIException(HttpStatus.BAD_REQUEST, ErrorCode.QUANTIDADE_INSUFICIENTE_ESTOQUE))
        .when(processadorEstoque)
        .validaDisponibilidadeParaAlteracao(item.getProduto(), 2, 11);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.alterarQuantidadeItemCarrinho(
                    cliente.getId(),
                    carrinho.getId(),
                    item.getId(),
                    CarrinhoDataHelper.criaAlterarQuantidadeRequest(11)));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusException());
    assertEquals(ErrorCode.QUANTIDADE_INSUFICIENTE_ESTOQUE, exception.getErrorCode());
    assertEquals(2, item.getQuantidade());
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }

  @Test
  void deveLancarErroAoAlterarQuantidadeEmCarrinhoNaoAtivo() {
    Cliente cliente = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoFinalizadoComUmItem(cliente);
    ItemCarrinho item = carrinho.getItensCarrinho().get(0);

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.alterarQuantidadeItemCarrinho(
                    cliente.getId(),
                    carrinho.getId(),
                    item.getId(),
                    CarrinhoDataHelper.criaAlterarQuantidadeRequest(3)));

    assertEquals(HttpStatus.CONFLICT, exception.getStatusException());
    assertEquals(ErrorCode.CARRINHO_NAO_ATIVO, exception.getErrorCode());
    assertEquals(2, item.getQuantidade());
    verifyNoInteractions(processadorEstoqueFactory);
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }

  @Test
  void deveLancarAcessoNegadoAoAlterarItemDeCarrinhoDeOutroCliente() {
    Cliente dono = CarrinhoDataHelper.criaCliente();
    Carrinho carrinho = CarrinhoDataHelper.criaCarrinhoAtivoComUmItem(dono);
    ItemCarrinho item = carrinho.getItensCarrinho().get(0);
    UUID idOutroCliente = UUID.randomUUID();

    when(carrinhoRepository.buscaCarrinhoPorId(carrinho.getId())).thenReturn(carrinho);

    APIException exception =
        assertThrows(
            APIException.class,
            () ->
                applicationService.alterarQuantidadeItemCarrinho(
                    idOutroCliente,
                    carrinho.getId(),
                    item.getId(),
                    CarrinhoDataHelper.criaAlterarQuantidadeRequest(3)));

    assertEquals(HttpStatus.FORBIDDEN, exception.getStatusException());
    assertEquals(ErrorCode.ACESSO_NEGADO, exception.getErrorCode());
    assertEquals(2, item.getQuantidade());
    verifyNoInteractions(processadorEstoqueFactory);
    verify(carrinhoRepository, never()).salva(any(Carrinho.class));
  }
}
