# Scrabble

Milestone 1:

Text-based Scrabble you play in the terminal. 2-4 players can place words or exchange tiles, and the game checks each move before updating the board and scores. Blank tiles and premium squares aren't in yet (that's Milestone 3).

Run:

java -jar Scrabble.jar

wordlist.txt is included inside the jar.

Moves use Scrabble notation:

- PLAY 8H HELLO places HELLO across starting at row 8, column H
- PLAY H8 HELLO places it down instead
- EXCHANGE AEI swaps those tiles and ends your turn
- PASS skips your turn
  
What's included: 

- Scrabble.jar - source code, compiled classes and JUnit tests
- src/ - the game code
- test/ - JUnit 5 tests
- wordlist.txt - the word list
- UML class diagram
- 2 sequence diagrams: exchanging tiles and placing a word
  
Current state:

Milestone 1 is complete. The game supports 2-4 players, shows each player's tiles, lets players place words using Scrabble notation, and checks every move (real words only, no overwriting tiles, reusing tiles already on the board). Scores update after each word, and players can exchange tiles to pass their turn. After every turn the board, scores and the next player's tiles are printed.

Data structures:

Tile bag - an ArrayList<Tile>, since the bag shrinks and grows as tiles are drawn and returned. It gets shuffled when it's created and whenever tiles go back in. We draw from the end of the list because removing the last item doesn't shift anything, and since the bag is shuffled the last tile is still random.

Player rack - also an ArrayList<Tile>, max 7 tiles. getRack() returns a copy so other classes can't change a player's tiles directly. To check if a player can spell a word, hasLetters goes through a copy of the rack and crosses off each letter it uses, so a word like EEL actually needs two E's.

Board - a Tile[15][15] array, so any square can be looked up directly by row and column. Empty squares are null.

Word list - a HashSet<String>, so checking if a word exists is quick instead of searching through 10,000 words every time.


Testing:


JUnit 5 tests are in test/:

TileTest - letter and points, lowercase gets converted to uppercase, toString

TileBagTest - starts with 98 tiles, correct letter count, drawing and returning tiles, drawing every tile until the bag is empty

PlayerTest - name and score, refilling the rack, hasLetters with repeated letters, removing letters, exchanging (normal case, missing letters, not enough tiles in the bag), adding to the score

BoardTest - placing tiles, not overwriting tiles, first word covering the centre, board labels matching Scrabble notation

WordListTest - valid and invalid words, upper and lowercase input

ScorerTest - letter values, word scores, scoring a new word, extending an existing word and the seven-tile bonus

GameModelTest - number of players, reading Scrabble notation, turn order
  
We didn't test the shuffle directly since it's random and a test for it could fail by chance.

Failing tests: none, all tests pass.

Known issues:

- Player.addTile doesn't check if the rack is full. It's only used to set up racks in tests, so it doesn't affect the game.

Contributions: Milestone 1

Kosi Chukwuezi: project setup, Tile, TileBag, Player, their JUnit tests, README

Iniodu Jackson: WordList, Scorer and their tests, exchanging tiles sequence diagram

Jordyn Bellamy: Create repository, Board and its tests, UML diagram, building the jar, submitting to Brightspace

Peculiar Ojediran: GameModel, its tests, placing-a-word sequence diagram

---

Milestone 2:

Scrabble now has a graphical interface and is played with the mouse instead of typed commands. 2-4 players take turns placing words, exchanging tiles or passing, and the game still checks each move before updating the board and scores. The game now uses the MVC pattern and the Java Event Model. Blank tiles and premium squares aren't in yet (that's Milestone 3).

Running it:

Make sure wordlist.txt is in the same folder as the jar, then run:

java -jar Scrabble.jar

To run it from IntelliJ, run ScrabbleFrame (it has the main method). GameModel no longer has a main method.

How to play:

- Pick the number of players (2-4) in the box that opens
- To place a word, click the square the word starts on (it turns yellow), type the whole word in the Letters box, pick Across or Down, then click Play Word
- If your word goes through tiles already on the board, type the whole word including those letters. For example, if WORD is on the board, click the W and type WATCH to play WATCH down
- To exchange tiles, type the letters you want to swap in the Letters box (for example AE) and click Exchange. This ends your turn
- To skip your turn, click Pass
- If a move isn't allowed, the reason is shown at the bottom of the window and it's still your turn

What's included:

- Scrabble.jar - source code, compiled classes and JUnit tests
- src/ - the game code
- test/ - JUnit 5 tests
- wordlist.txt - the word list
- UML class diagram, updated for Milestone 2
- 2 sequence diagrams, updated for the GUI: placing a word and exchanging tiles

Current state:

Milestone 2 is complete. The game opens in a JFrame and asks for the number of players. The window shows the board, every player's score, and the current player's tiles. Players place words, exchange tiles and pass using the mouse, and the game moves to the next player after each of these. Placed tiles are grey and the selected starting square is yellow. Every move is still checked by the model (real words only, no overwriting tiles, reusing tiles already on the board, first word on the centre square, words must connect).

The game follows MVC:

- Model: GameModel holds the game and enforces the rules. It doesn't use any Swing code
- View: ScrabbleFrame displays the game. It implements ScrabbleView, so the model can send it updates
- Controller: ScrabbleController handles every button click and calls the matching method on the model

It uses the Java Event Model: after every move, GameModel sends a ScrabbleEvent to each ScrabbleView. If the event's message is empty the move worked and the frame redraws itself from the model. Otherwise the message says why the move was rejected and the frame shows it.

Changes since Milestone 1:

- GameModel no longer has main, play, printState or the Scanner. The console game was replaced by the GUI, so the model doesn't need to read input or print anything anymore
- GameModel has a list of ScrabbleViews, with addScrabbleView, removeScrabbleView and notifyViews. This is how the Java Event Model tells the view the game changed, so the view never has to check the model by itself
- GameModel now notifies the views when a move is rejected too, so the reason can be shown in the window
- Added ScrabbleEvent, which extends EventObject. It carries the model as the source and a message that is empty if the move worked or holds the error if it didn't
- Added the ScrabbleView interface, ScrabbleFrame (the view) and ScrabbleController (the controller) to complete MVC
- The UML class diagram was updated with the four new classes and the new GameModel fields and methods, and the removed console methods were taken out
- The sequence diagrams now start from a mouse click in ScrabbleFrame and go through ScrabbleController, instead of starting from typed commands

New data structures:

Views - GameModel keeps an ArrayList<ScrabbleView>. A list lets more than one view watch the same game, and views can be added and removed.

Board buttons - ScrabbleFrame keeps a JButton[15][15] array that matches the board array, so updating the square at a row and column is a direct lookup.

The tile bag, player rack, board and word list are the same as in Milestone 1.

Testing:

There are no GUI tests, as allowed for this milestone. TileTest, TileBagTest, PlayerTest, BoardTest, WordListTest and ScorerTest are the same as in Milestone 1.

GameModelTest - updated for the new GameModel constructor (it no longer takes a Scanner). New tests check that views get an event with no message after a word, exchange or pass, that views get the error message after a rejected move, and that views can be added and removed.

Failing tests: none, all tests pass.

Known issues:

- Player.addTile still doesn't check if the rack is full. It's only used to set up racks in tests, so it doesn't affect the game.
- The current player's tiles are shown as text, for example A(1), instead of as tile buttons.
- The game has no ending yet. It keeps going until the window is closed, even if every player passes or the bag runs out.
- The word list includes some names and abbreviations that aren't allowed in real Scrabble.

Contributions: Milestone 2

Kosi Chukwuezi - Created ScrabbleView and ScrabbleEvent. Updated GameModel to notify views and removed Scanner input. Added view notification tests to GameModelTest.

Iniodu Jackson: Updated the UML class diagram for Milestone 2.

Jordyn Bellamy: ScrabbleFrame (the view), ScrabbleController (the controller), updating GameModelTest for the event model, README, building the jar, submitting to Brightspace

Peculiar Ojediran: Updated the two sequence diagrams for Milestone 2.

-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
Milestone 3:

Scrabble now has blank tiles, premium squares and AI players, and the game ends with final scoring. 2-4 players take turns, and any of them can be played by the computer.

Running it:

wordlist.txt is included inside the jar. Run it with Java 25:

java -jar Scrabble.jar

To run it from IntelliJ, run ScrabbleFrame.

How to play:

- Pick the number of human and AI players (2-4 total) in the box that opens
- Place words, exchange tiles and pass the same way as Milestone 2
- To use a blank tile, type ? where it goes in the word (for example C?T) and pick its letter in the box that opens. Blanks show in lowercase on the board and are worth 0 points. To exchange a blank, type ?
- Premium squares are labelled and coloured on the board: DL light blue, TL dark blue, DW pink and TW red. Hover over a square to see what it is. The centre square is a double word, and a premium only counts for the turn a new tile is placed on it
- AI players take their turns automatically. The status bar says when an AI is thinking, and the board updates once it plays

The game ends when the bag is empty and a player uses all their tiles, or when every player has had two scoreless turns in a row. Each player loses the points left on their rack, and a player who used all their tiles gains everyone else's leftover points. The final scores and winner are then shown.

What's included:

- Scrabble.jar - source code, compiled classes and JUnit tests
- src/ - the game code
- test/ - JUnit 5 tests
- wordlist.txt - the word list
- UML class diagram, updated for Milestone 3
- 2 sequence diagrams: placing a word on a premium square, and an AI player taking their turn

Current state:

Milestone 3 is complete. The bag has 100 tiles including 2 blanks, which can be played as any letter and are always worth 0 points. The board has the standard layout of double and triple letter and word squares, and premiums only count on the turn a tile is placed on them. Any player can be an AI, which plays the highest-scoring legal word it can find (see How the AI plays below). The Milestone 2 issues are fixed: the game now ends, and Player.addTile no longer lets a rack go over 7 tiles.

Changes since Milestone 2:

- Tile has a blank field, createBlank(), isBlank() and assignLetter(char). A played blank is a new Tile showing the chosen letter, worth 0, since letter is final
- A lowercase letter in a word means a blank (CaT), like in real Scrabble notation. GameModel passes blanks to Scorer as lowercase letters, and Scorer scores them as 0, so Scorer still works on a char[][]
- GameModel has scorelessTurns and gameOver, with isGameOver() and getWinners(). passTurn() now returns a boolean like the other moves
- ScrabbleController has chooseBlankLetters and ScrabbleFrame has askBlankLetter for the letter picker. ScrabbleFrame shows the final scores when the game ends
- Added the PremiumSquare enum and Board.getPremium(). Scorer applies premiums to new tiles, and ScrabbleFrame colours the premium squares
- Added AIPlayer, the AIStrategy interface, GreedyStrategy, PassStrategy and Move. GameModel takes human and AI player counts and runs AI turns, and ScrabbleFrame runs them on a background thread
- Added PlayerSetupDialog to pick the number of human and AI players
- ScrabbleEvent now carries the board, players, current player, game over and winners, and GameModel fills these in for every update. ScrabbleFrame reads everything it shows from the event instead of calling the model, and asks ScrabbleController to play the AI's move. This lowers the coupling between the model and the view (Milestone 2 feedback)
- The current player's tiles are shown as bold letters with their points written small, so they're easier to read (Milestone 2 feedback)
- Added JavaDocs to the private helper methods in GameModel (Milestone 2 feedback)
- The UML class diagram was updated with all of the above

How the AI plays:

On an AI player's turn, ScrabbleFrame starts a background thread so the window keeps working while the AI thinks. The AIPlayer gives its strategy the board and a copy of its rack. GreedyStrategy then goes through every word in the dictionary:

- It skips words the rack can't spell, counting letters already on the board and using blanks for missing letters
- For each word it tries every starting square, across and down. The word has to touch an existing tile, or cover the centre on the first move, and it can't have a tile right before or after it
- Every new letter has to make a real word in the other direction too
- Each placement that passes is scored with the same Scorer the game uses, so premiums, blanks and the bingo bonus all count. If the AI has a blank, it also tries putting the blank in different spots, since a blank on a premium square is worth less than a real tile there

The AI keeps the highest-scoring placement. Ties are broken the same way every time, so the AI is predictable. Back on the main thread, GameModel plays the move through playWord, which runs the same checks as a human move, so the AI can only make legal moves. If no word fits, the AI exchanges its whole rack, or passes if fewer than 7 tiles are left in the bag. The turn then moves on, and if the next player is also an AI its turn starts automatically. Each AI move takes well under a second, so a game with 1 human and 3 AI players runs smoothly.

New data structures:

The tile bag is still an ArrayList<Tile>, now with 100 tiles. The premium layout is a String[15] in Board, so getPremium() is a direct lookup. GreedyStrategy turns the rack into an int[26] of letter counts so it can quickly check which words the AI can spell.

Testing:

TileTest, TileBagTest, PlayerTest, ScorerTest and GameModelTest have new tests for blank tiles (creating, scoring and exchanging them), the 100-tile bag, the game ending and final scoring, and addTile on a full rack. PremiumScoringTest covers each premium type, stacked bonuses and blanks on premiums. GreedyStrategyTest checks the AI picks the best legal move. AIPlayerTest covers player setup, AI moves, and swapping or passing when the AI has no move.

There are no GUI tests.

Failing tests: none, all tests pass.

Known issues:

- The word list still includes some names and abbreviations that aren't allowed in real Scrabble
- The game ends after two scoreless rounds instead of the official six scoreless turns

Contributions: Milestone 3

Kosi Chukwuezi: Implemented AIPlayer, Move, PassStrategy, the player setup dialog, AI turns handling in GameModel and ScrabbleFrame, AIPlayerTest, GitHub Actions CI, UML class diagram.

Iniodu Jackson: Added the standard board layout with DL, TL, DW, and TW squares.
Updated scoring so premiums apply only when a new tile lands on them.
Displayed premium labels and colours in the GUI. JUnit tests.
Created the premium-square sequence diagram in PDF and draw.io formats.

Jordyn Bellamy: Blank tiles, the game ending and final scoring, the addTile rack check, the Java Event Model update (ScrabbleEvent carries the game state), the clearer rack display, GameModel JavaDocs, their JUnit tests, README, building the jar, submitting to Brightspace

Peculiar Ojediran: implemented the AI strategy. AI turn sequence diagram.

-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
Milestone 4:

Scrabble now has custom boards, undo and redo, and saving and loading games. Players can pick one of three board layouts at the start, undo and redo any number of turns, and save a game to a file and load it again later.

Running it:

wordlist.txt and the board files are included inside the jar. Run it with Java 25:

java -jar Scrabble.jar

To run it from IntelliJ, run ScrabbleFrame. See the User's Manual (PDF) for full instructions with screenshots.

How to play (new in Milestone 4):

- Pick the number of human and AI players and a board (Standard, Diamond or Cross) in the box that opens. The window title shows which board you're playing on
- Click Undo to take back the last turn, and Redo to play it again. You can undo and redo as many turns as you like. Making a new move after undoing clears the redo history
- If you undo back to an AI player's turn, the AI waits instead of playing straight away. Click Resume AI to let it play, or keep undoing
- To save, choose Game > Save Game... (Ctrl+S) and pick a file name. Saves end in .scrabble, and you're asked before an existing save is replaced
- To load, choose Game > Load Game... (Ctrl+O) and pick a save file. If the file can't be loaded, a message says why and your current game keeps going unchanged. You can't load while an AI is choosing its move

What's included:

- Scrabble.jar - source code, compiled classes, JUnit tests, wordlist.txt and the board files
- wordlist.txt - the word list
- User's Manual (PDF)
- UML class diagram, updated for Milestone 4
- 2 sequence diagrams: undoing a move, and loading a saved game

Current state:

Milestone 4 is complete, and every feature from Milestones 1 to 4 works. The game can be played on the standard board or one of two custom boards loaded from XML. Every turn (placing a word, exchanging, passing, and AI moves) can be undone and redone, including the bag order, every rack and score, whose turn it is and the game-over state. A game can be saved at any point and loaded later, including its board layout and its undo and redo history. Missing, damaged or wrong-type files are handled with a message instead of a crash.

Custom boards:

Each board is an XML file in src/boards/ with a name and 15 rows of 15 characters, one per square: . normal, d double letter, t triple letter, D double word, T triple word. The centre square should be D so the first word scores double. BoardLoader reads the files from the classpath, so they work both in IntelliJ and inside the jar. A missing or broken board file is skipped and a message is shown in the setup box, so the game still starts with the boards that did load.

Changes since Milestone 3:

Custom boards
- Added BoardLayout, which holds a board's name and its premium squares. Board now has a layout field, and getPremium() reads from it. Before, the only layout was a fixed String[] inside Board, so there was no way to use a different board. Board still falls back to that built-in layout when no layout is given (for example in the older tests)
- Added BoardLoader, which reads a board file and builds a BoardLayout, and BoardFormatException for files that are missing or broken. PremiumSquare.fromSymbol() turns a character from the file into a premium square
- PlayerSetupDialog has a board drop-down, and GameModel has a constructor that takes the chosen BoardLayout

Undo and redo
- Added GameState, a memento of everything that changes during a turn: the board's tiles, every rack and score, the bag, whose turn it is, the scoreless turn count and the game-over flag. Using a memento means undo doesn't have to know how to reverse each kind of move. It just puts back the state from before the move
- GameModel has an undo stack and a redo stack, and undo(), redo(), canUndo() and canRedo(). Before every successful move it pushes a GameState onto the undo stack and clears the redo stack. Rejected moves don't change the history
- Board, TileBag and Player have package-private methods to copy and restore their contents, so GameState can save and restore them without making their fields public
- ScrabbleEvent also carries whether undo and redo are available, so the frame can turn the buttons on and off, and whether the update came from undo or redo, so the frame can pause an AI turn instead of playing it straight away
- ScrabbleFrame has Undo, Redo and Resume AI buttons, and ScrabbleController handles them

Save and load
- GameModel, Board, BoardLayout, Tile, Player, TileBag, WordList, Scorer and GameState implement Serializable, and AIStrategy extends Serializable (so AIPlayer, GreedyStrategy and PassStrategy can be saved too). This lets the whole game be written to a file with one writeObject call
- GameModel's list of views is now transient and no longer final. Views are Swing windows, which shouldn't be saved. A private readObject method gives a loaded game a new empty list and checks that the saved fields make sense
- Added GameModel.saveGame(File) and the static GameModel.loadGame(File). Loading returns a new GameModel, so if it fails nothing has changed and the current game is untouched. Every kind of failure becomes an IOException with a message for the player (file missing, not a save file, damaged, or saved by a different version)
- Saving writes to a temporary file first and then moves it into place, so a save that fails part way can't break an older save with the same name
- ScrabbleFrame has a Game menu with Save Game and Load Game, using a JFileChooser. ScrabbleController's model is no longer final, because after loading it removes the window from the old game, adds it to the loaded one and redraws
- Save Game and Load Game work at any point, including after the game has ended and while an AI turn is paused by Undo

Changes to the UML class diagram:
- New classes: BoardLayout, BoardLoader and BoardFormatException for custom boards, and GameState for undo and redo
- New associations: Board has 0..1 BoardLayout, BoardLayout has 225 PremiumSquares, BoardLoader creates BoardLayouts and throws BoardFormatException, and PlayerSetupDialog uses BoardLoader. GameModel owns 0..* GameStates through its undo and redo stacks
- GameModel: added undoStack, redoStack, undo(), redo(), canUndo(), canRedo(), captureState(), restoreState(), recordAction(), saveGame(), loadGame() and readObject(). views is now transient
- Board, TileBag and Player: added the package-private snapshot and restore methods that GameState uses. Board also has the layout field and a Board(BoardLayout) constructor
- ScrabbleEvent: added undoAvailable, redoAvailable and historyNavigation
- ScrabbleFrame: added the Undo, Redo and Resume AI buttons, the file chooser, chooseSaveFile(), chooseLoadFile(), showError() and resetForLoadedGame(). ScrabbleController: model is no longer final, and added saveGame() and loadGame()
- PlayerSetupDialog: added the board drop-down and getSelectedLayout(). PremiumSquare: added fromSymbol()
- Every class that is part of a saved game is marked Serializable, and AIStrategy extends Serializable

New data structures:

Undo and redo stacks - GameModel keeps two ArrayDeque<GameState>, used as stacks. Undo always goes back to the most recent turn, so last in, first out is exactly what's needed, and push and pop are quick. ArrayDeque is used instead of the older Stack class, as the Java docs recommend.

GameState - copies the board as a Tile[15][15], each rack as a List<Tile>, the scores as an int[] and the bag as a List<Tile>. The arrays and lists are copied so later turns can't change an earlier snapshot. The Tile objects themselves are shared, since a Tile never changes after it's made.

Board layout - BoardLayout stores the premiums as a PremiumSquare[15][15], so getPremium() is still a direct lookup by row and column. The built-in String[] from Milestone 3 is only used when no layout is given.

Save file - the whole GameModel is written with Java serialization to a .scrabble file. The undo and redo stacks are saved with it, so you can still undo after loading. The dictionary is saved too (about 100 KB per save), so the move checker and the AI keep using the same word list after loading.

The tile bag, player rack, board grid and word list are the same as in Milestone 3.

Testing:

BoardLoaderTest - every board file loads, the custom boards differ from the standard one, a game uses the board it was given, and missing or broken files are rejected.

UndoRedoTest - undoing and redoing words, exchanges and passes restores the board, racks, scores, bag order and current player; several undos and redos in a row; a new move clears redo; undoing with no history changes nothing; rejected moves don't touch the history; undoing the end of the game restores the final scores; AI turns are recorded; snapshots don't share lists with the live game.

SaveLoadTest - saving then loading gives the same board, score, racks and turn; blank tiles keep their letter; undo still works after loading; a finished game stays finished; views aren't saved; missing files and files that aren't saves are rejected, and a failed load leaves the current game unchanged.

The tests from Milestones 1 to 3 are unchanged and still run. There are no GUI tests.

Failing tests: none, all tests pass.

Known issues:

- The word list still includes some names and abbreviations that aren't allowed in real Scrabble
- The game ends after two scoreless rounds instead of the official six scoreless turns
- After loading a game played on a different board, the window title still shows the old board's name until the game is restarted. The board itself is correct
- If an AI turn was paused by Undo and you then load a game where it's an AI's turn, that AI also waits for Resume AI instead of starting by itself
- A save made by an older version of the game can't be loaded after the saved classes change. The game shows a message saying the file is from a different version

Contributions: Milestone 4

Kosi Chukwuezi: Custom boards (BoardLayout, BoardLoader, BoardFormatException, the three XML board files, choosing a board in the setup box), BoardLoaderTest, UML class diagram

Iniodu Jackson: User's Manual, README, final JavaDoc pass, running all tests, building the jar

Jordyn Bellamy: Saving and loading games (serialization, the Game menu with JFileChooser, error handling for bad files), SaveLoadTest, the loading a saved game sequence diagram, submitting to Brightspace

Peculiar Ojediran: Undo and redo (GameState memento, the undo and redo stacks, the Undo, Redo and Resume AI buttons), UndoRedoTest, the undoing a move sequence diagram

Current State - Milestone 5 (Bonus)

Feature chosen: Feature 4 - Winner Celebration

How it works:

When the game ends, a celebration window appears with falling confetti, the winner's name in animated text and everyone's final scores. If there is a tie, all winners are displayed. Closing the window allows players to view the final board.

The rules for ending the game remain the same.

Implementation:
- CelebrationDialog.java - Displays the celebration window and uses a Swing Timer for the animations.
- ScrabbleFrame.showGameOver() - Updated to display the celebration window instead of the original Game Over message.
- No changes were made to the model classes. Saving, loading, undo, redo and existing tests still work as before.

Contributions: Milestone 5

Jordyn Bellamy: Created the celebration window (CelebrationDialog), confetti animation, animated winner text,  connected it to ScrabbleFrame.showGameOver().

Iniodu Jackson: Tested the celebration window from the jar file with a tie, a win and a game with an AI player

Peculiar Ojediran: Updated the Milestone 5 section of the README, final score display and tie handling.

Kosi Chukwuezi: Built the final JAR file with the source code, tests, README and board files, checked that it runs outside IntelliJ and submitted it to Brightspace.
