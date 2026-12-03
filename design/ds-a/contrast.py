import sys, json
sys.path.insert(0,'/workspace/malhou-ux/tokens')
from pal import cr, L
C=dict(
 primary='#1F6B45',onPrimary='#FFFFFF',primaryContainer='#0F3F28',onPrimaryContainer='#D7EFE3',
 secondary='#F1EFE6',onSecondary='#141413',secondaryContainer='#2F2F2C',onSecondaryContainer='#F1EFE6',
 tertiary='#F2C200',onTertiary='#141413',tertiaryContainer='#3A3000',onTertiaryContainer='#F2C200',
 error='#FFB4AB',onError='#690005',errorContainer='#5C1A16',onErrorContainer='#FFDAD6',
 background='#141413',onBackground='#F1EFE6',surface='#141413',onSurface='#F1EFE6',
 surfaceVariant='#2A2A27',onSurfaceVariant='#BDB9AB',
 surfaceContainerLowest='#0D0D0C',surfaceContainerLow='#191918',surfaceContainer='#1F1F1D',surfaceContainerHigh='#262624',surfaceContainerHighest='#2F2F2C',
 surfaceDim='#0D0D0C',surfaceBright='#34342F',
 outline='#8D8A7F',outlineVariant='#55534B',
 inverseSurface='#F1EFE6',inverseOnSurface='#141413',inversePrimary='#8FCBAA',scrim='#000000',surfaceTint='#1F6B45',
 # domínio
 fita='#F2C200',onFita='#141413',fitaContainer='#3A3000',
 osso='#F1EFE6',cinza='#BDB9AB',borracha='#141413',
 verdeTexto='#8FCBAA',
 success='#8ADBA8',onSuccess='#05321B',successContainer='#14502C',onSuccessContainer='#D3F0DE',
 samu='#C9281C',onSamu='#FFFFFF',samuContainer='#4A0F0C',onSamuContainer='#FFDAD6',
)
PAIRS=[
('onPrimary','primary','texto da placa verde (CTA)',4.5),
('onPrimaryContainer','primaryContainer','texto em contêiner verde',4.5),
('onSecondary','secondary','texto em botão osso',4.5),
('onSecondaryContainer','secondaryContainer','chips, selo Conservador',4.5),
('onTertiary','tertiary','texto sobre amarelo (etiqueta da IA)',4.5),
('onTertiaryContainer','tertiaryContainer','número amarelo em contêiner',4.5),
('onError','error','texto sobre erro de formulário',4.5),
('onErrorContainer','errorContainer','mensagem de erro',4.5),
('error','background','texto de erro no fundo',4.5),
('onBackground','background','texto principal',4.5),
('onSurface','surface','texto em superfície',4.5),
('onSurface','surfaceContainerHigh','texto em card',4.5),
('onSurface','surfaceContainerHighest','texto em card alto',4.5),
('onSurfaceVariant','background','texto secundário no fundo',4.5),
('onSurfaceVariant','surfaceContainer','texto secundário em card',4.5),
('onSurfaceVariant','surfaceVariant','texto em variante',4.5),
('onSurfaceVariant','surfaceContainerLowest','rótulos da bottom nav',4.5),
('fita','background','números e etiquetas amarelos no fundo',4.5),
('fita','surfaceContainer','número amarelo em card',4.5),
('onFita','fita','texto preto na etiqueta amarela',4.5),
('verdeTexto','background','link e ícone verde sobre o fundo',4.5),
('onPrimary','primary','ícone branco na placa',3.0),
('inverseOnSurface','inverseSurface','snackbar',4.5),
('onSuccess','success','texto sobre sucesso',4.5),
('success','background','texto de sucesso no fundo',4.5),
('onSuccessContainer','successContainer','estado Concluído',4.5),
('onSamu','samu','texto do botão SAMU 192',4.5),
('onSamuContainer','samuContainer','aviso de sintoma',4.5),
('samu','background','borda e ícone SAMU no fundo (UI)',3.0),
('outline','background','borda de campo (UI)',3.0),
('outline','surfaceContainer','borda de campo em card (UI)',3.0),
('primary','background','placa verde contra o fundo (UI) — ISENTO: a placa é identificada pelo rótulo (6,47:1) e pelo tamanho',-1),
('fita','samu','amarelo x vermelho SAMU (distinção por luminância)',3.0),
]
rows=[];bad=[]
for fg,bg,u,th in PAIRS:
    r=cr(C[fg],C[bg]); ok=(r>=th) if th>0 else True
    rows.append((fg,bg,u,th,round(r,2),ok))
    if not ok: bad.append((fg,bg,round(r,2)))
if __name__=='__main__':
    for r in rows: print(r)
    print('FALHAS',bad)
    json.dump({'colors':C,'rows':rows},open('contrast.json','w'),ensure_ascii=False,indent=1)
    md=['| Par (texto sobre fundo) | Uso | Mínimo | Razão | AA |','|---|---|---|---|---|']
    for fg,bg,u,th,r,ok in rows: md.append(f'| `{fg}` {C[fg]} sobre `{bg}` {C[bg]} | {u} | {(str(th)+':1') if th>0 else 'informativo'} | {r}:1 | {("isento" if th<0 else "passa") if ok else "REPROVA"} |')
    open('contrast.md','w').write('\n'.join(md)+'\n')
