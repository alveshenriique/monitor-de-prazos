# Regras de prazo

Regras usadas pelo prazos-service para calcular o vencimento de um prazo a partir da disponibilização de uma intimação no Diário da Justiça eletrônico, o DJe.

Esta é uma versão simplificada das regras do CPC. Ela serve para demonstrar o cálculo, não substitui a conferência de um advogado e precisa de revisão jurídica antes de qualquer uso real. O código fica em `services/prazos-service`, nos pacotes `domain.model` e `domain.service`.

Sempre que uma regra admite mais de uma leitura, o sistema escolhe a que produz o vencimento mais cedo. Um prazo calculado nunca deve vencer depois do correto.

## Termos

- **Disponibilização:** dia em que a intimação aparece no DJe.
- **Publicação:** dia em que a intimação se considera publicada.
- **Início da contagem:** primeiro dia contado do prazo, o dia 1.
- **Vencimento:** último dia do prazo.
- **Dia com expediente:** dia que não é fim de semana, feriado nacional nem feriado forense.
- **Dia útil:** dia com expediente normal, fora do recesso e de qualquer suspensão cadastrada.
- **Dia contado:** dia que entra na contagem do prazo.
- **Dia desconsiderado:** dia entre a disponibilização e o vencimento que não é a publicação nem um dia contado. Sempre tem um motivo.

## Tipos de dia

| Tipo | Motivo | Permite publicação | Conta no meio do prazo | Pode ser início ou vencimento |
|---|---|---|---|---|
| Dia útil | nenhum | sim | sim | sim |
| Fim de semana | `FIM_DE_SEMANA` | não | não | não |
| Feriado nacional | `FERIADO_NACIONAL` | não | não | não |
| Feriado forense | `FERIADO_FORENSE` | não | não | não |
| Recesso | `RECESSO` | sim | não | não |
| Suspensão de prazo | `SUSPENSAO_DE_PRAZO` | sim | não | não |
| Expediente alterado | `EXPEDIENTE_ALTERADO` | sim | sim | não, prorroga |

## Regras

### 1. Data de publicação

A data de publicação é o primeiro dia com expediente seguinte ao da disponibilização. Recesso, suspensão de prazo e expediente alterado não impedem a publicação.

Base legal: Lei 11.419/2006, art. 4º, § 3º, e CPC, art. 224, § 2º.

### 2. Início da contagem

A contagem começa no primeiro dia útil seguinte ao da publicação. O dia da publicação fica fora da contagem. Se esse dia cair no recesso ou numa suspensão de prazo, a contagem começa no primeiro dia útil depois do período. Se cair num dia de expediente alterado, o início é prorrogado para o próximo dia útil.

Base legal: CPC, art. 224, caput, § 1º e § 3º, art. 220, e Lei 11.419/2006, art. 4º, § 4º.

### 3. Contagem em dias úteis

A partir do início, entram na contagem os dias úteis e os dias de expediente alterado. Fins de semana, feriados, recesso e suspensões de prazo ficam fora. O dia de início é o dia 1.

Base legal: CPC, art. 219.

### 4. Vencimento

O vencimento é o N-ésimo dia contado, sendo N o prazo em dias. Se esse dia for de expediente alterado, o vencimento é prorrogado para o próximo dia útil. Como os dias sem expediente nunca são contados, o vencimento nunca cai neles.

Base legal: CPC, art. 224, § 1º, e Resolução CNJ 185/2013.

### 5. Fins de semana

Sábados e domingos não têm expediente forense.

Base legal: CPC, art. 216.

### 6. Recesso forense

De 20 de dezembro a 20 de janeiro, inclusive, o curso do prazo fica suspenso. O recesso suspende a contagem, não a publicação: a disponibilização e a publicação seguem os dias com expediente normais. Se o início da contagem cair no recesso, ele passa para o primeiro dia útil depois de 20 de janeiro. Um prazo já em curso para no dia 19 de dezembro e retoma depois de 20 de janeiro.

Base legal: CPC, art. 220.

### 7. Feriados nacionais

| Data | Feriado | Base legal |
|---|---|---|
| 1º de janeiro | Confraternização Universal | Lei 662/1949 |
| 21 de abril | Tiradentes | Lei 662/1949 |
| 1º de maio | Dia do Trabalho | Lei 662/1949 |
| 7 de setembro | Independência do Brasil | Lei 662/1949 |
| 12 de outubro | Nossa Senhora Aparecida | Lei 6.802/1980 |
| 2 de novembro | Finados | Lei 662/1949 |
| 15 de novembro | Proclamação da República | Lei 662/1949 |
| 20 de novembro, a partir de 2024 | Dia Nacional de Zumbi e da Consciência Negra | Lei 14.759/2023 |
| 25 de dezembro | Natal | Lei 662/1949 |

A Lei 662/1949 é citada com a redação dada pela Lei 10.607/2002. O 20 de novembro só é feriado nacional a partir de 2024, porque a Lei 14.759 é de dezembro de 2023. Os demais feriados valem para qualquer ano, sem considerar a data de cada lei.

### 8. Feriados forenses padrão

Os feriados móveis são calculados a partir do domingo de Páscoa, com um algoritmo próprio do calendário gregoriano, conhecido como algoritmo de Meeus, Jones e Butcher.

| Feriado | Data |
|---|---|
| Segunda-feira de Carnaval | Páscoa menos 48 dias |
| Terça-feira de Carnaval | Páscoa menos 47 dias |
| Sexta-feira Santa | Páscoa menos 2 dias |
| Corpus Christi | Páscoa mais 60 dias |

Nenhum deles é feriado nacional por lei federal. A Sexta-feira Santa e o Corpus Christi são feriados religiosos declarados por lei municipal, conforme a Lei 9.093/1995, art. 2º, que limita esses feriados a quatro por município, incluída a Sexta-feira da Paixão. O Carnaval não tem previsão em lei federal geral. Na Justiça Federal, a Lei 5.010/1966, art. 62, fixa como feriados a segunda e a terça de Carnaval e os dias da Semana Santa, de quarta-feira a domingo de Páscoa. Os demais tribunais definem o próprio calendário por ato administrativo.

O sistema trata os quatro dias como feriados forenses padrão porque a maior parte dos tribunais não tem expediente neles. Isto é uma simplificação, e o calendário real varia por tribunal. Diferenças entram como suspensões cadastradas.

Base legal: CPC, art. 216, para os dias sem expediente forense.

### 9. Expediente alterado padrão

A quarta-feira de Cinzas, Páscoa menos 46 dias, é tratada como dia de expediente alterado, porque na maior parte dos tribunais o expediente começa depois da hora normal. Ela conta no meio do prazo, permite publicação e prorroga o início ou o vencimento que cair nela.

Base legal: CPC, art. 224, § 1º.

### 10. Suspensões cadastradas

Períodos com data inicial, data final, tipo e motivo. Há dois tipos:

- **Suspensão de prazo:** feriado local ou portaria do tribunal que suspende prazos. Os dias saem da contagem, como no recesso, e não impedem a publicação. Base legal: CPC, art. 216, para feriados locais; as portarias de suspensão se apoiam no ato do próprio tribunal.
- **Expediente alterado:** indisponibilidade do sistema ou expediente reduzido. Só tem efeito se cair no dia do início ou do vencimento: nesse caso prorroga para o próximo dia útil. No meio da contagem o dia conta normalmente. Base legal: CPC, art. 224, § 1º, e Resolução CNJ 185/2013.

Os dois tipos tratam a suspensão como se não impedisse a publicação. Isso mantém o resultado conservador: se o dia não tinha expediente e a publicação deveria ter ido para depois, o vencimento correto seria igual ou posterior ao calculado.

## Motivo de um dia desconsiderado

Um mesmo dia pode ter mais de um motivo, como o Natal, que é feriado nacional dentro do recesso. Nesse caso vale o primeiro motivo desta ordem:

1. `FIM_DE_SEMANA`
2. `FERIADO_NACIONAL`
3. `FERIADO_FORENSE`
4. `RECESSO`
5. `SUSPENSAO_DE_PRAZO`
6. `EXPEDIENTE_ALTERADO`

A ordem vai do motivo mais restritivo ao menos restritivo. Assim o efeito de um dia é sempre o do seu motivo mais forte: um domingo dentro do recesso não permite publicação, e uma indisponibilidade cadastrada num feriado não muda nada.

O prazo calculado traz a lista dos dias desconsiderados, em ordem cronológica, do dia seguinte à disponibilização até o vencimento. Cada dia desse intervalo é exatamente uma destas coisas: a publicação, um dia contado ou um dia desconsiderado. Um dia de expediente alterado no meio do prazo é contado e não aparece na lista; no início ou no vencimento, ele é desconsiderado e aparece com o motivo `EXPEDIENTE_ALTERADO`.

## Fora do escopo

Evoluções previstas e não implementadas nesta versão:

- prazo em dobro para a Fazenda Pública, o Ministério Público e a Defensoria Pública, conforme os arts. 183, 180 e 186 do CPC;
- prazo em dobro para litisconsortes com procuradores diferentes em autos físicos, conforme o art. 229 do CPC;
- regras próprias de cada tribunal, como o calendário da Semana Santa da Justiça Federal e feriados estaduais e municipais, que hoje dependem de cadastro de suspensão;
- a duração mínima da indisponibilidade que gera prorrogação, prevista na Resolução CNJ 185/2013: hoje basta cadastrar o dia como expediente alterado;
- a vigência histórica dos feriados nacionais anteriores a 2024;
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
| C11 | Suspensão de prazo no meio da contagem | Portaria do tribunal e CPC, art. 216 | seg 19/10/2026 | 10 | ter 20/10/2026 | qua 21/10/2026 | seg 09/11/2026 |
| C12 | Prazo de 15 dias que atravessa o recesso | CPC, art. 220 | seg 14/12/2026 | 15 | ter 15/12/2026 | qua 16/12/2026 | sex 05/02/2027 |
| C13 | Disponibilização na véspera do recesso | CPC, art. 220 | sex 18/12/2026 | 5 | seg 21/12/2026 | qui 21/01/2027 | qua 27/01/2027 |
| C14 | Disponibilização dentro do recesso | CPC, art. 220 | ter 22/12/2026 | 5 | qua 23/12/2026 | qui 21/01/2027 | qua 27/01/2027 |
| C15 | Disponibilização na véspera do último dia do recesso | CPC, art. 220 | ter 19/01/2027 | 1 | qua 20/01/2027 | qui 21/01/2027 | qui 21/01/2027 |
| C16 | Vencimento na quarta-feira de Cinzas | CPC, art. 224, § 1º | ter 10/02/2026 | 3 | qua 11/02/2026 | qui 12/02/2026 | qui 19/02/2026 |
| C17 | Indisponibilidade no meio do prazo, sem efeito | CPC, art. 224, § 1º | seg 17/08/2026 | 5 | ter 18/08/2026 | qua 19/08/2026 | ter 25/08/2026 |
| C18 | Indisponibilidade no dia do vencimento | CPC, art. 224, § 1º, e Resolução CNJ 185/2013 | seg 17/08/2026 | 5 | ter 18/08/2026 | qua 19/08/2026 | qua 26/08/2026 |
| C19 | Indisponibilidade no dia do início | CPC, art. 224, § 1º | seg 17/08/2026 | 5 | ter 18/08/2026 | qui 20/08/2026 | qua 26/08/2026 |
| C20 | 20 de novembro antes da Lei 14.759/2023 | Lei 14.759/2023 | sex 17/11/2023 | 5 | seg 20/11/2023 | ter 21/11/2023 | seg 27/11/2023 |

Suspensões cadastradas nos casos:

- C11: suspensão de prazo de 23/10/2026 a 27/10/2026, por portaria do tribunal.
- C17: expediente alterado em qui 20/08/2026, por indisponibilidade do sistema.
- C18: expediente alterado em ter 25/08/2026, por indisponibilidade do sistema.
- C19: expediente alterado em qua 19/08/2026, por indisponibilidade do sistema.

### Contagem dia a dia

Legenda: **D** disponibilização, **P** publicação, números são os dias contados, **FDS** fim de semana, **FN** feriado nacional, **FF** feriado forense, **R** recesso, **SP** suspensão de prazo, **EA** expediente alterado.

**C01.** D sex 06/03/2026. Sáb 07 e dom 08 FDS. P seg 09. Ter 10 é 1, qua 11 é 2, qui 12 é 3, sex 13 é 4. Sáb 14 e dom 15 FDS. Seg 16 é 5, vencimento.
Desconsiderados: 07/03, 08/03, 14/03 e 15/03, FDS.

**C02.** D qui 12/03/2026. P sex 13. Sáb 14 e dom 15 FDS. Seg 16 é 1, vencimento.
Desconsiderados: 14/03 e 15/03, FDS.

**C03.** D sex 13/02/2026. Sáb 14 e dom 15 FDS. Seg 16 e ter 17 FF, Carnaval. P qua 18, quarta-feira de Cinzas: o expediente alterado permite a publicação. Qui 19 é 1, sex 20 é 2. Sáb 21 e dom 22 FDS. Seg 23 é 3, ter 24 é 4, qua 25 é 5, vencimento.
Desconsiderados: 14/02 e 15/02 FDS; 16/02 e 17/02 FF; 21/02 e 22/02 FDS.

**C04.** D qua 03/02/2027. P qui 04. Sex 05 é 1. Sáb 06 e dom 07 FDS. Seg 08 e ter 09 FF, Carnaval. Qua 10, quarta-feira de Cinzas, EA no meio da contagem, é 2. Qui 11 é 3, sex 12 é 4. Sáb 13 e dom 14 FDS. Seg 15 é 5, vencimento.
Desconsiderados: 06/02 e 07/02 FDS; 08/02 e 09/02 FF; 13/02 e 14/02 FDS.

**C05.** D qua 01/04/2026. P qui 02. Sex 03 FF, Sexta-feira Santa. Sáb 04 e dom 05 FDS. Seg 06 é 1, ter 07 é 2, qua 08 é 3, qui 09 é 4, sex 10 é 5, vencimento.
Desconsiderados: 03/04 FF; 04/04 e 05/04 FDS.

**C06.** D qui 25/03/2027. Sex 26 FF, Sexta-feira Santa. Sáb 27 e dom 28 FDS. P seg 29. Ter 30 é 1, qua 31 é 2, qui 01/04 é 3, sex 02/04 é 4. Sáb 03 e dom 04 FDS. Seg 05 é 5, vencimento.
Desconsiderados: 26/03 FF; 27/03, 28/03, 03/04 e 04/04 FDS.

**C07.** D seg 20/04/2026. Ter 21 FN, Tiradentes. P qua 22. Qui 23 é 1, sex 24 é 2. Sáb 25 e dom 26 FDS. Seg 27 é 3, ter 28 é 4, qua 29 é 5, vencimento.
Desconsiderados: 21/04 FN; 25/04 e 26/04 FDS.

**C08.** D qui 19/11/2026. Sex 20 FN, Consciência Negra. Sáb 21 e dom 22 FDS. P seg 23. Ter 24 é 1, qua 25 é 2, qui 26 é 3, sex 27 é 4. Sáb 28 e dom 29 FDS. Seg 30 é 5, vencimento.
Desconsiderados: 20/11 FN; 21/11, 22/11, 28/11 e 29/11 FDS.

**C09.** D ter 02/06/2026. P qua 03. Qui 04 FF, Corpus Christi. Sex 05 é 1. Sáb 06 e dom 07 FDS. Seg 08 é 2, ter 09 é 3, qua 10 é 4, qui 11 é 5, vencimento.
Desconsiderados: 04/06 FF; 06/06 e 07/06 FDS.

**C10.** D qua 13/05/2026. P qui 14. Sex 15 é 1. Sáb 16 e dom 17 FDS. Seg 18 a sex 22 são 2 a 6. Sáb 23 e dom 24 FDS. Seg 25 a sex 29 são 7 a 11. Sáb 30 e dom 31 FDS. Seg 01/06 é 12, ter 02 é 13, qua 03 é 14. Qui 04 FF, Corpus Christi. Sex 05 é 15, vencimento.
Desconsiderados: 16/05, 17/05, 23/05, 24/05, 30/05 e 31/05 FDS; 04/06 FF.

**C11.** Suspensão de prazo de sex 23/10 a ter 27/10/2026. D seg 19/10. P ter 20. Qua 21 é 1, qui 22 é 2. Sex 23 SP. Sáb 24 e dom 25 FDS, que prevalece sobre a suspensão. Seg 26 e ter 27 SP. Qua 28 é 3, qui 29 é 4, sex 30 é 5. Sáb 31 e dom 01/11 FDS. Seg 02/11 FN, Finados. Ter 03 é 6, qua 04 é 7, qui 05 é 8, sex 06 é 9. Sáb 07 e dom 08 FDS. Seg 09 é 10, vencimento.
Desconsiderados: 23/10 SP; 24/10 e 25/10 FDS; 26/10 e 27/10 SP; 31/10 e 01/11 FDS; 02/11 FN; 07/11 e 08/11 FDS.

**C12.** D seg 14/12/2026. P ter 15. Qua 16 é 1, qui 17 é 2, sex 18 é 3. Sáb 19 e dom 20 FDS. De seg 21/12 a qua 20/01/2027 o prazo fica suspenso pelo recesso, com estes motivos: 21 a 24/12 R; 25/12 FN, Natal; 26 e 27/12 FDS; 28 a 31/12 R; 01/01 FN, Confraternização Universal; 02 e 03/01 FDS; 04 a 08/01 R; 09 e 10/01 FDS; 11 a 15/01 R; 16 e 17/01 FDS; 18 a 20/01 R. Qui 21/01 é 4, sex 22 é 5. Sáb 23 e dom 24 FDS. Seg 25 a sex 29 são 6 a 10. Sáb 30 e dom 31 FDS. Seg 01/02 a sex 05/02 são 11 a 15, vencimento.
Desconsiderados: 37 dias, sendo 14 FDS, 2 FN e 21 R. Conferência: de 15/12 a 05/02 há 53 dias, que são a publicação, 15 dias contados e 37 desconsiderados.

**C13.** D sex 18/12/2026. Sáb 19 e dom 20 FDS. P seg 21/12: o recesso não impede a publicação. O primeiro dia útil depois da publicação seria ter 22/12, que está no recesso, então a contagem começa depois dele. 22 a 24/12 R; 25/12 FN; 26 e 27/12 FDS; 28 a 31/12 R; 01/01 FN; 02 e 03/01 FDS; 04 a 08/01 R; 09 e 10/01 FDS; 11 a 15/01 R; 16 e 17/01 FDS; 18 a 20/01 R. Qui 21/01 é 1, sex 22 é 2. Sáb 23 e dom 24 FDS. Seg 25 é 3, ter 26 é 4, qua 27 é 5, vencimento.
Desconsiderados: 34 dias, sendo 12 FDS, 2 FN e 20 R. Conferência: de 19/12 a 27/01 há 40 dias, que são a publicação, 5 dias contados e 34 desconsiderados.

**C14.** D ter 22/12/2026, dentro do recesso. P qua 23/12: o recesso não impede a publicação. O primeiro dia útil depois da publicação seria qui 24/12, no recesso. 24/12 R; 25/12 FN; 26 e 27/12 FDS; 28 a 31/12 R; 01/01 FN; 02 e 03/01 FDS; 04 a 08/01 R; 09 e 10/01 FDS; 11 a 15/01 R; 16 e 17/01 FDS; 18 a 20/01 R. Qui 21/01 é 1, sex 22 é 2. Sáb 23 e dom 24 FDS. Seg 25 é 3, ter 26 é 4, qua 27 é 5, vencimento.
Desconsiderados: 30 dias, sendo 10 FDS, 2 FN e 18 R. Conferência: de 23/12 a 27/01 há 36 dias, que são a publicação, 5 dias contados e 30 desconsiderados.

**C15.** D ter 19/01/2027. P qua 20/01, último dia do recesso: o recesso não impede a publicação. Qui 21 é 1, vencimento.
Desconsiderados: nenhum.

**C16.** D ter 10/02/2026. P qua 11. Qui 12 é 1, sex 13 é 2. Sáb 14 e dom 15 FDS. Seg 16 e ter 17 FF, Carnaval. Qua 18, quarta-feira de Cinzas, seria o dia 3 e o vencimento, mas é EA, então o vencimento é prorrogado. Qui 19 é 3, vencimento.
Desconsiderados: 14/02 e 15/02 FDS; 16/02 e 17/02 FF; 18/02 EA.

**C17.** Expediente alterado em qui 20/08/2026. D seg 17/08. P ter 18. Qua 19 é 1. Qui 20 é 2: a indisponibilidade no meio do prazo não tem efeito. Sex 21 é 3. Sáb 22 e dom 23 FDS. Seg 24 é 4, ter 25 é 5, vencimento.
Desconsiderados: 22/08 e 23/08 FDS.

**C18.** Expediente alterado em ter 25/08/2026. D seg 17/08. P ter 18. Qua 19 é 1, qui 20 é 2, sex 21 é 3. Sáb 22 e dom 23 FDS. Seg 24 é 4. Ter 25 seria o dia 5 e o vencimento, mas é EA, então o vencimento é prorrogado. Qua 26 é 5, vencimento.
Desconsiderados: 22/08 e 23/08 FDS; 25/08 EA.

**C19.** Expediente alterado em qua 19/08/2026. D seg 17/08. P ter 18. Qua 19 seria o início, mas é EA, então o início é prorrogado. Qui 20 é 1, sex 21 é 2. Sáb 22 e dom 23 FDS. Seg 24 é 3, ter 25 é 4, qua 26 é 5, vencimento.
Desconsiderados: 19/08 EA; 22/08 e 23/08 FDS.

**C20.** D sex 17/11/2023. Sáb 18 e dom 19 FDS. P seg 20/11/2023: antes de 2024 o 20 de novembro não era feriado nacional. Ter 21 é 1, qua 22 é 2, qui 23 é 3, sex 24 é 4. Sáb 25 e dom 26 FDS. Seg 27 é 5, vencimento.
Desconsiderados: 18/11, 19/11, 25/11 e 26/11, FDS.

### Mudanças em relação à primeira versão da tabela

- C05 e C06: a Sexta-feira Santa passou de feriado nacional para feriado forense. As datas não mudaram.
- C11: a suspensão passou a ser do tipo suspensão de prazo. As datas não mudaram.
- C13: publicação de 21/01/2027 para 21/12/2026, início de 22/01 para 21/01/2027 e vencimento de 28/01 para 27/01/2027.
- C14: publicação de 21/01/2027 para 23/12/2026, início de 22/01 para 21/01/2027 e vencimento de 28/01 para 27/01/2027.
- C15: publicação de 21/01 para 20/01/2027, início de 22/01 para 21/01/2027 e vencimento de 22/01 para 21/01/2027.
- C12, C03 e C04 foram conferidos de novo com as regras novas e não mudaram.
- C16 a C20 são casos novos.

## Páscoa de referência

O algoritmo da Páscoa é conferido contra datas conhecidas: 23/03/2008, 21/04/2019, 31/03/2024, 20/04/2025, 05/04/2026, 28/03/2027, 16/04/2028 e 25/04/2038.
