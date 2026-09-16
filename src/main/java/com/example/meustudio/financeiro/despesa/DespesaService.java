package com.example.meustudio.financeiro.despesa;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.meustudio.shared.BusinessException;
import com.example.meustudio.shared.NotFoundException;

import jakarta.transaction.Transactional;

@Service
public class DespesaService {
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private final DespesaRepository repository;
    private final Clock clock;

    @Autowired
    public DespesaService(DespesaRepository repository) {
        this(repository, Clock.system(FUSO_HORARIO));
    }

    DespesaService(DespesaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public DespesaResponse criar(DespesaRequest request) {
        var despesa = new Despesa();
        despesa.atualizar(request);
        return resposta(repository.save(despesa));
    }

    @Transactional
    public DespesaResponse atualizar(UUID id, DespesaRequest request) {
        var despesa = buscar(id);
        despesa.atualizar(request);
        return resposta(repository.save(despesa));
    }

    @Transactional
    public DespesaResponse pagar(UUID id, PagamentoDespesaRequest request) {
        var despesa = buscar(id);
        if (despesa.getSituacao() == SituacaoDespesa.CANCELADA)
            throw new BusinessException("Restaure a despesa antes de registrar o pagamento");
        despesa.pagar(request);
        return resposta(repository.save(despesa));
    }

    @Transactional
    public DespesaResponse desfazerPagamento(UUID id) {
        var despesa = buscar(id);
        if (despesa.getSituacao() != SituacaoDespesa.PAGA)
            throw new BusinessException("Somente despesas pagas podem ter o pagamento desfeito");
        despesa.desfazerPagamento();
        return resposta(repository.save(despesa));
    }

    @Transactional
    public DespesaResponse cancelar(UUID id) {
        var despesa = buscar(id);
        despesa.cancelar();
        return resposta(repository.save(despesa));
    }

    @Transactional
    public DespesaResponse restaurar(UUID id) {
        var despesa = buscar(id);
        if (despesa.getSituacao() != SituacaoDespesa.CANCELADA)
            throw new BusinessException("Somente despesas canceladas podem ser restauradas");
        despesa.restaurar();
        return resposta(repository.save(despesa));
    }

    @Transactional
    public void excluir(UUID id) {
        if (!repository.existsById(id)) throw new NotFoundException("Despesa não encontrada");
        repository.deleteById(id);
    }

    public DespesaPaginaResponse listar(DespesaFiltro filtro, int page, int size) {
        if (page < 0 || size < 1 || size > 50)
            throw new BusinessException("page deve ser maior ou igual a zero e size deve estar entre 1 e 50");
        LocalDate hoje = hoje();
        var pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "vencimento", "id"));
        return DespesaPaginaResponse.fromPage(repository.findAll(filtro.toSpecification(hoje), pageable)
                .map(item -> DespesaResponse.fromEntity(item, hoje)));
    }

    private Despesa buscar(UUID id) {
        return repository.buscarParaAtualizar(id)
                .orElseThrow(() -> new NotFoundException("Despesa não encontrada"));
    }

    private DespesaResponse resposta(Despesa despesa) {
        return DespesaResponse.fromEntity(despesa, hoje());
    }

    private LocalDate hoje() {
        return LocalDate.now(clock.withZone(FUSO_HORARIO));
    }
}
