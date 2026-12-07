package br.com.wakax.wakax_ecommerce.pedido.application.service;

import java.util.UUID;

import javax.transaction.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import br.com.wakax.wakax_ecommerce.carrinho.application.repository.CarrinhoRepository;
import br.com.wakax.wakax_ecommerce.carrinho.domain.Carrinho;
import br.com.wakax.wakax_ecommerce.estoque.application.service.EstoqueService;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pagamento.application.repository.PagamentoRepository;
import br.com.wakax.wakax_ecommerce.pagamento.domain.StatusPagamento;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.EnderecoUpdateRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.PedidoListResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.PedidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.repository.PedidoRepository;
import br.com.wakax.wakax_ecommerce.pedido.domain.Pedido;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;
import br.com.wakax.wakax_ecommerce.pessoa.domain.StatusPessoa;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Service
@RequiredArgsConstructor
@Log4j2
public class PedidoApplicationService implements PedidoService {

  private final PedidoRepository pedidoRepository;
  private final CarrinhoRepository carrinhoRepository;
  private final EstoqueService estoqueService;
  private final PagamentoRepository pagamentoRepository;

  @Override
  @Transactional
  public PedidoResponse cadastraPedido(PedidoRequest request) {
    log.info("[start] PedidoApplicationService - cadastraPedido");
    Carrinho carrinho = carrinhoRepository.buscaCarrinhoPorId(request.getIdCarrinho());

    if (carrinho.getCliente().getPessoa().getStatus() != StatusPessoa.ATIVO) {
      throw APIException.build(HttpStatus.CONFLICT, "Cliente inativo não pode realizar pedidos.");
    }

    carrinho.validaItemsProdutosAtivos();

    Pedido pedido = new Pedido(request, carrinho);
    pedidoRepository.salva(pedido);
    log.debug("[finish] PedidoApplicationService - cadastraPedido");
    return new PedidoResponse(pedido);
  }

  @Override
  public PedidoResponse buscaPedidoPorId(UUID idPedido) {
    log.debug("[start] PedidoApplicationService - buscaPedidoPorId");
    var pedido = pedidoRepository.buscaPedidoPorId(idPedido);
    log.debug("[finish] PedidoApplicationService - buscaPedidoPorId");
    return new PedidoResponse(pedido);
  }

  @Override
  @Transactional
  public void atualizarStatus(UUID idPedido, StatusPedido novoStatus) {
    log.debug("[start] PedidoApplicationService - atualizarStatus");
    Pedido pedido = pedidoRepository.buscaPedidoPorId(idPedido);
    pedido.atualizarStatus(novoStatus);

    if (novoStatus == StatusPedido.CANCELADO || novoStatus == StatusPedido.ESTORNADO) {
      liberarEstoqueReservado(pedido);
    }

    pedidoRepository.salva(pedido);
    log.debug("[finish] PedidoApplicationService - atualizarStatus");
  }

  @Override
  @Transactional
  public void cancelaPedido(UUID idPedido, String motivo) {
    log.debug("[start] PedidoApplicationService - cancelaPedido");
    Pedido pedido = pedidoRepository.buscaPedidoPorId(idPedido);
    pedido.cancelar(motivo);
    liberarEstoqueReservado(pedido);
    reverterPagamento(idPedido, motivo);
    pedidoRepository.salva(pedido);
    log.debug("[finish] PedidoApplicationService - cancelaPedido");
  }

  private void reverterPagamento(UUID idPedido, String motivo) {
    pagamentoRepository
        .buscaPagamentoPorPedidoId(idPedido)
        .ifPresent(
            pagamento -> {
              if (pagamento.getStatusPagamento() == StatusPagamento.PAGO) {
                pagamento.estornoPagamento(motivo);
                pagamentoRepository.salva(pagamento);
              } else if (pagamento.getStatusPagamento() == StatusPagamento.AGUARDANDO) {
                pagamento.cancelarPagamento(motivo);
                pagamentoRepository.salva(pagamento);
              }
            });
  }

  private void liberarEstoqueReservado(Pedido pedido) {
    pedido
        .getItensPedido()
        .forEach(
            item -> estoqueService.liberaReserva(item.getProduto().getId(), item.getQuantidade()));
  }

  @Override
  @Transactional
  public void alteraEnderecoEntrega(UUID idPedido, EnderecoUpdateRequest enderecoUpdateRequest) {
    log.debug("[start] PedidoApplicationService - alteraEnderecoEntrega");

    Pedido pedido = pedidoRepository.buscaPedidoPorId(idPedido);
    if (!pedido.podeAlterarEndereco()) {
      throw new APIException(
          HttpStatus.CONFLICT,
          ErrorCode.PEDIDO_NAO_PERMITE_ALTERACAO_ENDERECO,
          pedido.getStatus(),
          idPedido);
    }
    pedido.alteraEndereco(enderecoUpdateRequest);
    pedidoRepository.salva(pedido);

    log.debug("[finish] PedidoApplicationService - alteraEnderecoEntrega");
  }

  @Override
  public Page<PedidoListResponse> buscarTodosPedidosComFiltro(
      PedidoFilterRequest pedidoFilterRequest, Pageable pageable, UUID idCliente) {
    log.debug("[start] PedidoApplicationService - buscarTodosPedidosComFiltro");
    Page<PedidoListResponse> pedidoListResponses =
        pedidoRepository
            .buscarPedidosPorClienteComFiltro(pedidoFilterRequest.getStatus(), pageable, idCliente)
            .map(PedidoListResponse::new);
    log.debug("[finish] PedidoApplicationService - buscarTodosPedidosComFiltro");
    return pedidoListResponses;
  }
}
