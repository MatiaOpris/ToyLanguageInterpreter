import controller.Controller;
import controller.IController;
import model.ProgramCatalog;
import model.state.ISymbolTable;
import model.state.MapTypeEnvironment;
import model.state.ProgramState;
import model.statement.IStatement;
import model.type.IType;
import repository.IRepository;
import repository.Repository;
import view.ExitCommand;
import view.RunExampleCommand;
import view.TextMenu;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        List<IStatement> allExamples = ProgramCatalog.getHardcodedExamples();

        TextMenu menu = new TextMenu();
        menu.addCommand(new ExitCommand("0", "Exit"));

        int exampleNumber = 1;
        for (IStatement statement : allExamples) {
            try {
                ISymbolTable<String, IType> typeEnvironment = new MapTypeEnvironment();
                statement.typecheck(typeEnvironment);
                ProgramState programState = ProgramCatalog.createProgramState(statement);

                String logFilePath = "log" + exampleNumber + ".txt";
                IRepository repository = new Repository(logFilePath);
                repository.addProgramState(programState);

                IController controller = new Controller(repository);
                controller.toggleDisplayFlag();

                menu.addCommand(new RunExampleCommand(
                        String.valueOf(exampleNumber),
                        statement.toString(),
                        controller
                ));
            } catch (Exception e) {
                System.err.println("Error loading example " + exampleNumber + ": " + e.getMessage());
            }
            exampleNumber++;
        }

        menu.show();
    }
}
