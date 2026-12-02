package br.com.wakax.wakax_ecommerce.pedido.application.api;

import java.util.UUID;

import javax.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.AtualizarStatusPedidoRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.CancelaPedidoRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.EnderecoUpdateRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoFilterRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.PedidoListResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.api.response.PedidoResponse;
import br.com.wakax.wakax_ecommerce.pedido.application.service.PedidoService;
import br.com.wakax.wakax_ecommerce.pedido.domain.StatusPedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RestController
@RequiredArgsConstructor
@Log4j2
public class PedidoController implements PedidoAPI {
  private final PedidoService pedidoService;

  @Override
  public PedidoResponse cadastraPedido(@Valid PedidoRequest pedidoRequest) {
    log.debug("[start] PedidoController - cadastraPedido");
    PedidoResponse response = pedidoService.cadastraPedido(pedidoRequest);
    log.debug("[finish] PedidoController - cadastraPedido");
    return response;
  }

  @Override
  public PedidoResponse buscaPedidoPorId(UUID idPedido) {
    log.debug("[start] PedidoController - buscaPedidoPorId");
    PedidoResponse response = pedidoService.buscaPedidoPorId(idPedido);
    log.debug("[finish] PedidoController - buscaPedidoPorId");
    return response;
  }

  @Override
  public void atualizarStatus(UUID idPedido, AtualizarStatusPedidoRequest request) {
    log.debug("[start] PedidoController - atualizarStatus");
    if (request.getStatus() == StatusPedido.ESTORNADO) {
      throw new APIException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.PEDIDO_STATUS_NAO_PERMITIDO_MANUALMENTE,
          request.getStatus());
    }
    pedidoService.atualizarStatus(idPedido, request.getStatus());
    log.debug("[finish] PedidoController - atualizarStatus");
  }

  @Override
  public void cancelaPedido(UUID idPedido, CancelaPedidoRequest request) {
    log.debug("[start] PedidoController - cancelaPedido");
    pedidoService.cancelaPedido(idPedido, request.getMotivo());
    log.debug("[finish] PedidoController - cancelaPedido");
  }

  @Override
  public void alteraEnderecoPedido(UUID idPedido, EnderecoUpdateRequest enderecoUpdateRequest) {
    log.debug("[start] PedidoController - alteraEnderecoPedido");
    pedidoService.alteraEnderecoEntrega(idPedido, enderecoUpdateRequest);
    log.debug("[finish] PedidoController - alteraEnderecoPedido");
  }

  @Override
  public Page<PedidoListResponse> buscaPedidoPorClienteId(
      PedidoFilterRequest pedidoFilterRequest, Pageable pageable, UUID idCliente) {
    log.debug("[start] PedidoController - buscaPedidoPorClienteId");
    log.debug("[info] idCliente: {}", idCliente);
    log.debug("[info] filtro: {}", pedidoFilterRequest.getStatus());
    Page<PedidoListResponse> pedidoListResponses =
        pedidoService.buscarTodosPedidosComFiltro(pedidoFilterRequest, pageable, idCliente);
    log.debug("[finish] PedidoController - buscaPedidoPorClienteId");
    return pedidoListResponses;
  }
}
