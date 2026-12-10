# Regras de prazo

Regras usadas pelo prazos-service para calcular o vencimento de um prazo a partir da disponibilização de uma intimação no Diário da Justiça eletrônico, o DJe.

Esta é uma versão simplificada das regras do CPC. Ela serve para demonstrar o cálculo e precisa ser revisada por uma advogada antes da publicação do repositório. O código fica em `services/prazos-service`, nos pacotes `domain.model` e `domain.service`.

## Termos

- **Disponibilização:** dia em que a intimação aparece no DJe.
- **Publicação:** dia em que a intimação se considera publicada.
- **Início da contagem:** primeiro dia contado do prazo, o dia 1.
- **Vencimento:** último dia do prazo, o N-ésimo dia útil.
- **Dia desconsiderado:** dia sem contagem, sempre com um motivo.

## Regras

### 1. Data de publicação

A data de publicação é o primeiro dia útil seguinte ao da disponibilização no DJe.

Base legal: Lei 11.419/2006, art. 4º, § 3º, e CPC, art. 224, § 2º.

### 2. Início da contagem

A contagem começa no primeiro dia útil seguinte ao da publicação. O dia da publicação fica fora da contagem.

Base legal: CPC, art. 224, caput e § 3º, e Lei 11.419/2006, art. 4º, § 4º.

### 3. Contagem em dias úteis

Só dias úteis entram na contagem. O dia de início é o dia 1, e o vencimento é o N-ésimo dia útil, sendo N o prazo em dias. Como o vencimento é sempre um dia útil, a regra de prorrogação do vencimento que cai em dia sem expediente já fica atendida pela própria contagem.

Base legal: CPC, art. 219 e art. 224, § 1º.

### 4. Fins de semana

Sábados e domingos não são dias úteis.

Base legal: CPC, art. 216.

### 5. Recesso forense

De 20 de dezembro a 20 de janeiro, inclusive, não há contagem. Os dias desse período também não servem como data de publicação nem como início da contagem. Uma intimação disponibilizada dentro do recesso se considera publicada no primeiro dia útil depois de 20 de janeiro.

Base legal: CPC, art. 220.

### 6. Feriados nacionais fixos

| Data | Feriado | Base legal |
|---|---|---|
| 1º de janeiro | Confraternização Universal | Lei 662/1949 |
| 21 de abril | Tiradentes | Lei 662/1949 |
| 1º de maio | Dia do Trabalho | Lei 662/1949 |
| 7 de setembro | Independência do Brasil | Lei 662/1949 |
| 12 de outubro | Nossa Senhora Aparecida | Lei 6.802/1980 |
| 2 de novembro | Finados | Lei 662/1949 |
| 15 de novembro | Proclamação da República | Lei 662/1949 |
| 20 de novembro | Dia Nacional de Zumbi e da Consciência Negra | Lei 14.759/2023 |
| 25 de dezembro | Natal | Lei 662/1949 |

A Lei 662/1949 é citada com a redação dada pela Lei 10.607/2002.

### 7. Feriados móveis

Os feriados móveis são calculados a partir do domingo de Páscoa, com um algoritmo próprio do calendário gregoriano, conhecido como algoritmo de Meeus, Jones e Butcher.

| Feriado | Data | Tipo no sistema |
|---|---|---|
| Sexta-feira Santa | Páscoa menos 2 dias | Feriado nacional |
| Segunda-feira de Carnaval | Páscoa menos 48 dias | Feriado forense |
| Terça-feira de Carnaval | Páscoa menos 47 dias | Feriado forense |
| Corpus Christi | Páscoa mais 60 dias | Feriado forense |

Isto é uma simplificação. Carnaval e Corpus Christi não são feriados nacionais por lei; o sistema os trata como feriados forenses padrão porque a maior parte dos tribunais não tem expediente nesses dias. O calendário real varia por tribunal. A Justiça Federal, por exemplo, segue a Lei 5.010/1966, art. 62, que também suspende o expediente de quarta-feira a domingo da Semana Santa. Diferenças como essa entram no sistema como suspensões cadastradas.

Base legal: CPC, art. 216, para os dias sem expediente forense.

### 8. Suspensões cadastradas

Feriados locais, indisponibilidades do sistema e outras suspensões do tribunal são cadastrados como períodos com data inicial, data final e motivo. Todos os dias de uma suspensão ficam fora da contagem.

Base legal: CPC, art. 216, e art. 224, § 1º, para a indisponibilidade da comunicação eletrônica.

## Motivo de um dia desconsiderado

Um mesmo dia pode ter mais de um motivo para ficar fora da contagem, como o Natal, que é feriado nacional dentro do recesso. Nesse caso vale o primeiro motivo desta ordem:

1. `FIM_DE_SEMANA`
2. `FERIADO_NACIONAL`
3. `FERIADO_FORENSE`
4. `RECESSO`
5. `SUSPENSAO`

A ordem vai do motivo mais permanente ao mais específico. Um sábado dentro de uma suspensão aparece como fim de semana, porque ficaria fora da contagem mesmo sem a suspensão.

O prazo calculado traz a lista de todos os dias desconsiderados entre o dia seguinte à disponibilização e o vencimento, inclusive os que deslocaram a publicação e o início da contagem. Essa lista explica a data no painel.

## Fora do escopo

Evoluções previstas e não implementadas nesta versão:

- prazo em dobro para a Fazenda Pública, o Ministério Público e a Defensoria Pública, conforme os arts. 183, 180 e 186 do CPC;
- prazo em dobro para litisconsortes com procuradores diferentes em autos físicos, conforme o art. 229 do CPC;
- regras próprias de cada tribunal, como o calendário da Semana Santa da Justiça Federal, a quarta-feira de Cinzas com expediente reduzido e feriados estaduais e municipais, que hoje dependem de cadastro de suspensão;
- prazos contados em meses ou anos, conforme o art. 132 do Código Civil, e prazos em horas.

## Casos de teste

Casos contados à mão, dia a dia, sem usar o código. O teste `CalculadoraDePrazoTest` usa exatamente estes casos. Datas no formato dia/mês/ano.

| Caso | Cenário | Base legal principal | Disponibilização | Prazo | Publicação | Início | Vencimento |
|---|---|---|---|---|---|---|---|
| C01 | Disponibilização numa sexta-feira | Lei 11.419/2006, art. 4º, § 3º | sex 06/03/2026 | 5 | seg 09/03/2026 | ter 10/03/2026 | seg 16/03/2026 |
| C02 | Prazo de 1 dia com fim de semana antes do início | CPC, art. 224, § 3º | qui 12/03/2026 | 1 | sex 13/03/2026 | seg 16/03/2026 | seg 16/03/2026 |
| C03 | Carnaval entre a disponibilização e a publicação | CPC, art. 216 | sex 13/02/2026 | 5 | qua 18/02/2026 | qui 19/02/2026 | qua 25/02/2026 |
| C04 | Carnaval no meio da contagem | CPC, art. 219 | qua 03/02/2027 | 5 | qui 04/02/2027 | sex 05/02/2027 | seg 15/02/2027 |
| C05 | Sexta-feira Santa entre a publicação e o início | CPC, art. 224, § 3º | qua 01/04/2026 | 5 | qui 02/04/2026 | seg 06/04/2026 | sex 10/04/2026 |
| C06 | Véspera da Sexta-feira Santa | Lei 11.419/2006, art. 4º, § 3º | qui 25/03/2027 | 5 | seg 29/03/2027 | ter 30/03/2027 | seg 05/04/2027 |
| C07 | Véspera de Tiradentes | Lei 11.419/2006, art. 4º, § 3º | seg 20/04/2026 | 5 | qua 22/04/2026 | qui 23/04/2026 | qua 29/04/2026 |
| C08 | Véspera da Consciência Negra | Lei 14.759/2023 | qui 19/11/2026 | 5 | seg 23/11/2026 | ter 24/11/2026 | seg 30/11/2026 |
| C09 | Corpus Christi entre a publicação e o início | CPC, art. 224, § 3º | ter 02/06/2026 | 5 | qua 03/06/2026 | sex 05/06/2026 | qui 11/06/2026 |
| C10 | Prazo de 15 dias com Corpus Christi antes do vencimento | CPC, art. 219 | qua 13/05/2026 | 15 | qui 14/05/2026 | sex 15/05/2026 | sex 05/06/2026 |
| C11 | Suspensão cadastrada no meio do prazo | CPC, art. 224, § 1º | seg 19/10/2026 | 10 | ter 20/10/2026 | qua 21/10/2026 | seg 09/11/2026 |
| C12 | Prazo de 15 dias que atravessa o recesso | CPC, art. 220 | seg 14/12/2026 | 15 | ter 15/12/2026 | qua 16/12/2026 | sex 05/02/2027 |
| C13 | Disponibilização na véspera do recesso | CPC, art. 220 | sex 18/12/2026 | 5 | qui 21/01/2027 | sex 22/01/2027 | qui 28/01/2027 |
| C14 | Disponibilização dentro do recesso | CPC, art. 220 | ter 22/12/2026 | 5 | qui 21/01/2027 | sex 22/01/2027 | qui 28/01/2027 |
| C15 | Disponibilização na véspera do último dia do recesso | CPC, art. 220 | ter 19/01/2027 | 1 | qui 21/01/2027 | sex 22/01/2027 | sex 22/01/2027 |

No caso C11 há uma suspensão cadastrada de 23/10/2026 a 27/10/2026, por indisponibilidade do sistema.

### Contagem dia a dia

Legenda: **D** disponibilização, **P** publicação, números são os dias contados, **FDS** fim de semana, **FN** feriado nacional, **FF** feriado forense, **R** recesso, **S** suspensão.

**C01.** D sex 06/03. Sáb 07 e dom 08 FDS. P seg 09. Ter 10 é 1, qua 11 é 2, qui 12 é 3, sex 13 é 4. Sáb 14 e dom 15 FDS. Seg 16 é 5, vencimento.
Desconsiderados: 07/03, 08/03, 14/03 e 15/03, FDS.

**C02.** D qui 12/03. P sex 13. Sáb 14 e dom 15 FDS. Seg 16 é 1, vencimento.
Desconsiderados: 14/03 e 15/03, FDS.

**C03.** D sex 13/02/2026. Sáb 14 e dom 15 FDS. Seg 16 e ter 17 FF, Carnaval. P qua 18. Qui 19 é 1, sex 20 é 2. Sáb 21 e dom 22 FDS. Seg 23 é 3, ter 24 é 4, qua 25 é 5, vencimento.
Desconsiderados: 14/02 e 15/02 FDS; 16/02 e 17/02 FF; 21/02 e 22/02 FDS.

**C04.** D qua 03/02/2027. P qui 04. Sex 05 é 1. Sáb 06 e dom 07 FDS. Seg 08 e ter 09 FF, Carnaval. Qua 10 é 2, qui 11 é 3, sex 12 é 4. Sáb 13 e dom 14 FDS. Seg 15 é 5, vencimento.
Desconsiderados: 06/02 e 07/02 FDS; 08/02 e 09/02 FF; 13/02 e 14/02 FDS.

**C05.** D qua 01/04/2026. P qui 02. Sex 03 FN, Sexta-feira Santa. Sáb 04 e dom 05 FDS. Seg 06 é 1, ter 07 é 2, qua 08 é 3, qui 09 é 4, sex 10 é 5, vencimento.
Desconsiderados: 03/04 FN; 04/04 e 05/04 FDS.

**C06.** D qui 25/03/2027. Sex 26 FN, Sexta-feira Santa. Sáb 27 e dom 28 FDS. P seg 29. Ter 30 é 1, qua 31 é 2, qui 01/04 é 3, sex 02/04 é 4. Sáb 03 e dom 04 FDS. Seg 05 é 5, vencimento.
Desconsiderados: 26/03 FN; 27/03, 28/03, 03/04 e 04/04 FDS.

**C07.** D seg 20/04/2026. Ter 21 FN, Tiradentes. P qua 22. Qui 23 é 1, sex 24 é 2. Sáb 25 e dom 26 FDS. Seg 27 é 3, ter 28 é 4, qua 29 é 5, vencimento.
Desconsiderados: 21/04 FN; 25/04 e 26/04 FDS.

**C08.** D qui 19/11/2026. Sex 20 FN, Consciência Negra. Sáb 21 e dom 22 FDS. P seg 23. Ter 24 é 1, qua 25 é 2, qui 26 é 3, sex 27 é 4. Sáb 28 e dom 29 FDS. Seg 30 é 5, vencimento.
Desconsiderados: 20/11 FN; 21/11, 22/11, 28/11 e 29/11 FDS.

**C09.** D ter 02/06/2026. P qua 03. Qui 04 FF, Corpus Christi. Sex 05 é 1. Sáb 06 e dom 07 FDS. Seg 08 é 2, ter 09 é 3, qua 10 é 4, qui 11 é 5, vencimento.
Desconsiderados: 04/06 FF; 06/06 e 07/06 FDS.

**C10.** D qua 13/05/2026. P qui 14. Sex 15 é 1. Sáb 16 e dom 17 FDS. Seg 18 a sex 22 são 2 a 6. Sáb 23 e dom 24 FDS. Seg 25 a sex 29 são 7 a 11. Sáb 30 e dom 31 FDS. Seg 01/06 é 12, ter 02 é 13, qua 03 é 14. Qui 04 FF, Corpus Christi. Sex 05 é 15, vencimento.
Desconsiderados: 16/05, 17/05, 23/05, 24/05, 30/05 e 31/05 FDS; 04/06 FF.

**C11.** Suspensão de sex 23/10 a ter 27/10/2026. D seg 19/10. P ter 20. Qua 21 é 1, qui 22 é 2. Sex 23 S. Sáb 24 e dom 25 FDS, que prevalece sobre a suspensão. Seg 26 e ter 27 S. Qua 28 é 3, qui 29 é 4, sex 30 é 5. Sáb 31 e dom 01/11 FDS. Seg 02/11 FN, Finados. Ter 03 é 6, qua 04 é 7, qui 05 é 8, sex 06 é 9. Sáb 07 e dom 08 FDS. Seg 09 é 10, vencimento.
Desconsiderados: 23/10 S; 24/10 e 25/10 FDS; 26/10 e 27/10 S; 31/10 e 01/11 FDS; 02/11 FN; 07/11 e 08/11 FDS.

**C12.** D seg 14/12/2026. P ter 15. Qua 16 é 1, qui 17 é 2, sex 18 é 3. Sáb 19 e dom 20 FDS. De seg 21/12 a qua 20/01/2027, recesso, com estes motivos: 21 a 24/12 R; 25/12 FN, Natal; 26 e 27/12 FDS; 28 a 31/12 R; 01/01 FN, Confraternização Universal; 02 e 03/01 FDS; 04 a 08/01 R; 09 e 10/01 FDS; 11 a 15/01 R; 16 e 17/01 FDS; 18 a 20/01 R. Qui 21/01 é 4, sex 22 é 5. Sáb 23 e dom 24 FDS. Seg 25 a sex 29 são 6 a 10. Sáb 30 e dom 31 FDS. Seg 01/02 a sex 05/02 são 11 a 15, vencimento.
Desconsiderados: 37 dias, sendo 14 FDS, 2 FN e 21 R. Conferência: de 15/12 a 05/02 há 53 dias, dos quais 16 são úteis, a publicação e os 15 dias contados.

**C13.** D sex 18/12/2026. Sáb 19 e dom 20 FDS. De 21/12 a 20/01/2027 recesso, com os mesmos motivos do C12. P qui 21/01. Sex 22 é 1. Sáb 23 e dom 24 FDS. Seg 25 é 2, ter 26 é 3, qua 27 é 4, qui 28 é 5, vencimento.
Desconsiderados: 35 dias, sendo 12 FDS, 2 FN e 21 R. Conferência: de 19/12 a 28/01 há 41 dias, dos quais 6 são úteis.

**C14.** D ter 22/12/2026, dentro do recesso. De 23/12 a 20/01/2027: 23 e 24/12 R; 25/12 FN; 26 e 27/12 FDS; 28 a 31/12 R; 01/01 FN; 02 e 03/01 FDS; 04 a 08/01 R; 09 e 10/01 FDS; 11 a 15/01 R; 16 e 17/01 FDS; 18 a 20/01 R. P qui 21/01. Sex 22 é 1. Sáb 23 e dom 24 FDS. Seg 25 é 2, ter 26 é 3, qua 27 é 4, qui 28 é 5, vencimento.
Desconsiderados: 31 dias, sendo 10 FDS, 2 FN e 19 R. Conferência: de 23/12 a 28/01 há 37 dias, dos quais 6 são úteis.

**C15.** D ter 19/01/2027. Qua 20/01 R, último dia do recesso. P qui 21. Sex 22 é 1, vencimento.
Desconsiderados: 20/01 R.

## Páscoa de referência

O algoritmo da Páscoa é conferido contra datas conhecidas: 23/03/2008, 21/04/2019, 31/03/2024, 20/04/2025, 05/04/2026, 28/03/2027, 16/04/2028 e 25/04/2038.
