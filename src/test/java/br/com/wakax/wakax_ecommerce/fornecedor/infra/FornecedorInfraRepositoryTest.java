package br.com.wakax.wakax_ecommerce.fornecedor.infra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.wakax.wakax_ecommerce.fornecedor.application.service.FornecedorDataHelper;
import br.com.wakax.wakax_ecommerce.fornecedor.domain.Fornecedor;
import br.com.wakax.wakax_ecommerce.pessoa.domain.StatusPessoa;

@ExtendWith(MockitoExtension.class)
class FornecedorInfraRepositoryTest {

  @Mock private FornecedorJPARepository fornecedorJPARepository;

  @InjectMocks private FornecedorInfraRepository fornecedorInfraRepository;

  @Test
  void devePermitirInativarFornecedorReativado() {
    Fornecedor fornecedor = FornecedorDataHelper.criarFornecedorInativo();
    UUID idFornecedor = fornecedor.getId();
    fornecedor.reativar();
    when(fornecedorJPARepository.findById(idFornecedor)).thenReturn(Optional.of(fornecedor));

    fornecedorInfraRepository.inativar(idFornecedor);

    assertEquals(StatusPessoa.INATIVO, fornecedor.getPessoa().getStatus());
    assertNotNull(fornecedor.getDataReativacao());
    verify(fornecedorJPARepository).save(fornecedor);
  }
}
