# SurvivalRegionClaimPlugin
ダイヤモンドを使用し、土地を保護します<br>
1.8.8のSpigotで動作します<br>

## 依存するプラグイン
* [worldedit-bukkit-6.1.3](https://dev.bukkit.org/projects/worldedit/files/922048)<br>
* [worldguard-6.1](https://dev.bukkit.org/projects/worldguard/files/881691)<br>

## 使い方
1. `/playerregion togglewand` を実行
2. 金の斧を使ってWorldEditと同じように右クリック左クリックで2地点を選択
3. `/playerregion checkprice` を実行し、値段を確認
4. `/playerregion claim <id>` を実行することで、ダイヤを消費し土地を保護できます、保護した土地の名前はidに入力した文字列になります

## コマンド一覧
* `/playerregion togglewand` wandmodeを有効にするか無効にするか変更できます
* `/playerregion claim <id>` ダイヤを消費し土地を保護できます、保護した土地の名前はidに入力した文字列になります
* `/playerregion remove <id>` 土地保護を解除します、その際設定された分のダイヤモンドが返ってきます(Configファイルで量を調整できます)
* `/playerregion list` 保護している土地を確認します
* `/playerregion checkprice` 選択している大きさで土地を保護する場合の値段か確認します(Configファイルで値段を調整できます)
* `/playerregion memberlist <id>` 保護している土地のメンバーを確認します
* `/playerregion addmember <id> <player>` 保護している土地にメンバーを追加します
* `/playerregion removemember <id> <player>` 保護している土地のメンバーを消去します

### 管理者向けコマンド
権限: `survivalregionclaimplugin.commands.playerregion.admin`（デフォルト: OP）<br>
※ ワールド名を省略した場合は実行プレイヤーの現在ワールドが対象になります（コンソール実行時はワールド名必須）。<br>
* `/playerregion admin add <id> [world]` 既存のWorldGuard保護をこのプラグインの管理対象（SQLite）に追加します
* `/playerregion admin remove <id> [world]` 指定した保護をこのプラグインの管理対象（SQLite）から削除します（WorldGuardの保護自体は削除されません）
* `/playerregion admin list [world]` SQLiteに登録されている管理対象保護の一覧を表示します

## 1.0.x から 2.0.0 へのアップデートについて
2.0.0 より、このプラグインで保護した土地を SQLite（`regions.db`）で管理するよう仕様を変更しました。<br>
1.0.x 以前で保護された既存の土地は初期状態では SQLite に登録されていないため、プレイヤーから `/playerregion list`・`remove`・メンバー操作などの対象として認識されません。<br>
引き続きこのプラグインの管理対象にしたい保護については、アップデート後に管理者権限で以下のコマンドを実行して SQLite へ追加してください。<br>
* `/playerregion admin add <id> [world]`

## Config
* `blockprice` 1ブロック当たりのダイヤモンドの金額を指定できます、小数点以下は切り上げられます(1ブロック`0.5`ダイヤモンドで設定した場合、2ブロックまで1ダイヤモンドで保護できる)
* `regionlimit` 保護できる土地の数の上限を指定できます
* `removereturnpricemultiplier` 土地を消去した際に帰ってくるダイヤの割合を指定できます(`0.0`で1つも返ってこない、`1.0`で全額返ってくる)
* `worldblacklist` ネザーなど、土地保護をさせたくないワールドを指定できます
* `wandtype` 土地保護の範囲指定に使用するアイテムを指定できます

## Forkする場合
依存関係（Spigot API / WorldEdit / WorldGuard）はMavenリポジトリから自動解決されます。<br>
