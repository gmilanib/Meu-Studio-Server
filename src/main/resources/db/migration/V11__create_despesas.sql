CREATE TABLE despesas (
    id UUID PRIMARY KEY,
    descricao VARCHAR(160) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    tipo VARCHAR(12) NOT NULL,
    situacao VARCHAR(12) NOT NULL,
    valor_previsto NUMERIC(12, 2) NOT NULL,
    vencimento DATE NOT NULL,
    data_pagamento DATE,
    valor_pago NUMERIC(12, 2),
    meio_pagamento VARCHAR(30),
    fornecedor VARCHAR(120),
    observacoes VARCHAR(1000),
    CONSTRAINT ck_despesas_descricao
        CHECK (btrim(descricao) <> ''),
    CONSTRAINT ck_despesas_categoria
        CHECK (btrim(categoria) <> ''),
    CONSTRAINT ck_despesas_tipo
        CHECK (tipo IN ('FIXA', 'VARIAVEL')),
    CONSTRAINT ck_despesas_situacao
        CHECK (situacao IN ('PENDENTE', 'PAGA', 'CANCELADA')),
    CONSTRAINT ck_despesas_valor_previsto
        CHECK (valor_previsto > 0),
    CONSTRAINT ck_despesas_pagamento
        CHECK (
            (situacao = 'PAGA'
                AND data_pagamento IS NOT NULL
                AND valor_pago > 0
                AND btrim(meio_pagamento) <> '')
            OR
            (situacao <> 'PAGA'
                AND data_pagamento IS NULL
                AND valor_pago IS NULL
                AND meio_pagamento IS NULL)
        )
);

CREATE INDEX idx_despesas_vencimento ON despesas (vencimento);
CREATE INDEX idx_despesas_data_pagamento ON despesas (data_pagamento);
CREATE INDEX idx_despesas_situacao ON despesas (situacao);
