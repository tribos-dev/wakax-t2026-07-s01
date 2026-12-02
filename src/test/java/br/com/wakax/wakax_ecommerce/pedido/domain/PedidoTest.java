package br.com.wakax.wakax_ecommerce.pedido.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;

class PedidoTest {

  @Test
  void deveCancelarPedidoERegistrarMotivo() {
    Pedido pedido = Pedido.builder().status(StatusPedido.CRIADO).build();

    pedido.cancelar("Cliente desistiu");

    assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
    assertEquals("Cliente desistiu", pedido.getMotivoCancelamento());
  }

  @Test
  void deveLancarErroAoCancelarPedidoNaoElegivel() {
    Pedido pedido = Pedido.builder().status(StatusPedido.ENVIADO).build();

    APIException erro = assertThrows(APIException.class, () -> pedido.cancelar("Cliente desistiu"));

    assertEquals(ErrorCode.PEDIDO_TRANSICAO_INVALIDA, erro.getErrorCode());
    assertEquals(StatusPedido.ENVIADO, pedido.getStatus());
    assertNull(pedido.getMotivoCancelamento());
  }
}
