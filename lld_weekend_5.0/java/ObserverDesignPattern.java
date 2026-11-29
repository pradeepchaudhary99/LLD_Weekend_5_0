import java.util.ArrayList;
import java.util.List;

interface YoutubeObserver{
    void notifyMe(String videoName);
}

class Pradeep implements YoutubeObserver{
    @Override
    public void notifyMe(String videoName) {
        System.out.println("Pradeep Got message from youtube Video uploaded: "+videoName );
    }
}

class Shiv implements YoutubeObserver{
    @Override
    public void notifyMe(String videoName) {
        System.out.println("Shiv Got message from youtube Video uploaded: "+videoName );
    }
}

interface YoutubeObservable{
    void subscribe(YoutubeObserver observer);
    void unsubscribe(YoutubeObserver observer);
}

class YoutubeChannel implements YoutubeObservable{
    
    List<YoutubeObserver> observers = new ArrayList<>();

    @Override
    public void subscribe(YoutubeObserver observer) {
        observers.add(observer);
    }

    @Override
    public void unsubscribe(YoutubeObserver observer) {
        observers.remove(observer);
    } 
    
    private void triggerNotify(String videoName){

        for(YoutubeObserver observer : observers){
            observer.notifyMe(videoName);
        }
    }


    void uploadVideo(String name){
        
        triggerNotify(name);
    }
}



public class ObserverDesignPattern {
    public static void main(String[] args) {
        Pradeep pradeep = new Pradeep();
        Shiv shiv       = new Shiv();

        YoutubeChannel channel = new YoutubeChannel();
        channel.subscribe(pradeep);
        channel.subscribe(shiv);
        
        channel.uploadVideo(" LLD Roadmap");
    }
}
