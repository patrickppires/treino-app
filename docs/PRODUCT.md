# Malhou: contexto do produto

Registro do contexto passado pelo dono do produto (dez/2026). Leia antes de propor features.

## Hoje
- App nativo Android (Kotlin + Compose) com módulo KMP `shared` (domínio, regras, triagem).
- Publicado na Play Store **só na trilha interna** (alguns testadores). Pacote `br.com.malhou`.
- Suporte a **Wear OS** faz parte da visão do produto. Ainda não há módulo `wear` neste repositório.
- Sem backend, conta, cobrança ou chamada de modelo (ver README).

## Para onde vamos
1. **Assinatura** que libera **treinos gerados por IA**.
2. Para a IA montar um treino possível, ela precisa saber **quais máquinas existem na academia do usuário**.
   - Um **wizard de máquinas** (hoje: o seletor por swipe, `ui/selector`) que o usuário preenche **quando quiser**,
     aos poucos. Progresso salvo; dá para parar e voltar.
3. **Base colaborativa**: o inventário que um usuário marca pode ser reaproveitado por nós para **pré-preencher**
   a mesma academia para outros usuários. O formato de troca é `inventory/GymInventoryContribution`
   (módulo `shared`). Só ids do catálogo e "tem / não tem", sem dado pessoal.
4. **Mockups (imagens)**: o usuário associa a imagem à máquina real que vê na academia.
   - Mockups de **máquinas** e de **exercícios**. Ficam para depois; o registro de quais faltam está em
     `docs/MOCKUPS.md` e `design/mockups/*.csv`. Enquanto a imagem não existe, o app mostra o `MachineGlyph`.

## Decisões em aberto
- Backend/cobrança (Play Billing + servidor para a IA e para a base colaborativa).
- Como agregar contribuições de várias pessoas (ex.: maioria de votos por máquina, mínimo de N contribuições).
- Identificação da academia (lugar do Google Maps? id próprio?).
- Estilo visual dos mockups (ver `design/ds-a`).
