package game.board;

public class InvalidPlacementException extends RuntimeException {
    public InvalidPlacementException(String message) {
        super(message);
    }
    public InvalidPlacementException(){
        super();
    }
}
