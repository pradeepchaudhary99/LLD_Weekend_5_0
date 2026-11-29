

interface PaymentStrategy{
    void pay(int amount);
}

class UPI implements PaymentStrategy{

    @Override
    public void pay(int amount) {
        System.out.println("UPI payment");
    }

}

class Card implements PaymentStrategy{

    @Override
    public void pay(int amount) {
        System.out.println("Card payment");
    }

}


class Amazon{
    PaymentStrategy strategy;

    void setStrategy(PaymentStrategy strategy){
        this.strategy = strategy;
    }

    void payOrderAmount(int amount){
        strategy.pay(amount);
    }

}


public class StrategyDesign{
    public static void main(String[] args) {
        Amazon amazon = new Amazon();
        amazon.setStrategy(new Card());
        amazon.payOrderAmount(213);
    }
}