

interface Payment{
    void makePayment(int amount);
}

class CardPayment implements Payment{

    @Override
    public void makePayment(int amount) {
        System.out.println("Card Payment 100 lines of code running");
    }

}

class UPIPayment implements Payment{

    @Override
    public void makePayment(int amount) {
        System.out.println("UPI Payment 100 lines of code running");
    }
    
}

class RateLimiter{
 //1000 lines of to run rate limiting
}

abstract class PaymentDecorator implements Payment {
    protected Payment wrapped;
    public PaymentDecorator(Payment wrapped){
        this.wrapped = wrapped;
    }
}

class RateLimiterDecorator extends PaymentDecorator{

    public RateLimiterDecorator(Payment wrapped) {
            super(wrapped);
    }
    
        @Override
    public void makePayment(int amount) {
        System.out.println("1000 lines of new rate limiting logic");
        wrapped.makePayment(amount);
    }
    
}





// class RateLimiterDecorator implements Payment{
//     private Payment wrapped;
//     // private RateLimiter rateLimiter;

//     public RateLimiterDecorator(Payment wrapped){
//         this.wrapped = wrapped;
//     }
//     @Override
//     public void makePayment(int amount) {
//         //1000 lines of rate limiting logic
//         // rateLimiter.rateLimit(); 
//         System.out.println("100 lines of rate limiting logic");
//         wrapped.makePayment(amount);
//     }
// }

class LBDecorator implements Payment{
    private Payment wrapped;
    // private RateLimiter rateLimiter;

    public LBDecorator(Payment wrapped){
        this.wrapped = wrapped;
    }
    @Override
    public void makePayment(int amount) {
        //1000 lines of rate limiting logic
        // rateLimiter.rateLimit(); 
        System.out.println("100 lines of Load balancing logic");
        wrapped.makePayment(amount);
    }
}

public class DecoratorDesignPatternDemo{
    public static void main(String[] args) {
        Payment payment = new LBDecorator(new RateLimiterDecorator(new UPIPayment())));
        payment.makePayment(1000);
    }
}