package server;

import dataaccess.DataNotFoundException;
import model.CreateGameResult;
import handler.Handler;
import model.ListGamesResult;
import model.LoginResult;
import model.RegisterResult;
import io.javalin.*;
import io.javalin.http.Context;
import server.websocket.WebSocketHandler;
import service.*;
import com.google.gson.Gson;

import java.util.Map;

public class Server {

    private final Javalin javalin;
    private Handler handler;
    private WebSocketHandler wsHandler;

    public Server() throws Exception {

        wsHandler = new WebSocketHandler();

        javalin = Javalin.create(config -> config.staticFiles.add("web"))
                .post("/user", this::registerUser)
                .delete("/db", this::clearDB)
                .post("/session", this::loginUser)
                .delete("/session", this::logoutUser)
                .post("/game", this::createGame)
                .get("/game", this::listGames)
                .put("/game", this::joinGame)
                .ws("/ws", ws -> {
                    ws.onConnect(wsHandler);
                    ws.onMessage(wsHandler);
                    ws.onClose(wsHandler);
                });
        // Register your endpoints and exception handlers here.

    }



    private void logoutUser(Context ctx){
        try {
            handler = new Handler();
            handler.logout(ctx);
        } catch (UnauthorizedException e) {
            handleError(ctx, 401, e.getMessage());
        } catch (Exception e) {
            handleError(ctx, 500, e.getMessage());
        }
    }

    private void loginUser(Context ctx) {
        try {
            handler = new Handler();
            LoginResult response = handler.login(ctx);
            handleSuccess(ctx, response);
        } catch (IllegalArgumentException | DataNotFoundException e){
            handleError(ctx, 400, e.getMessage());
        }
        catch (UnauthorizedException e) {
            handleError(ctx, 401, e.getMessage());
        }
        catch (Exception e){
            handleError(ctx, 500, e.getMessage());
        }
    }

    private void registerUser(Context ctx) {
        try {
            handler = new Handler();
            RegisterResult response = handler.register(ctx);
            handleSuccess(ctx, response);
        } catch (IllegalArgumentException e) {
            handleError(ctx, 400, e.getMessage());
        } catch (AlreadyTakenException e) {
            handleError(ctx, 403, e.getMessage());
        } catch (Exception e) {
            handleError(ctx, 500, e.getMessage());
        }

    }

    private void createGame(Context ctx) {
        try {
            handler = new Handler();
            CreateGameResult response = handler.createGame(ctx);
            handleSuccess(ctx, response);
        } catch (IllegalArgumentException e) {
            handleError(ctx, 400, e.getMessage());
        } catch (UnauthorizedException e) {
            handleError(ctx, 401, e.getMessage());
        } catch (Exception e) {
            handleError(ctx, 500, e.getMessage());
        }
    }

    private void listGames(Context ctx) {
        try{
            handler = new Handler();
            ListGamesResult response = handler.listGames(ctx);
            handleSuccess(ctx, response);
        } catch (UnauthorizedException e) {
            handleError(ctx, 401, e.getMessage());
        }
        catch (Exception e) {
            handleError(ctx, 500, e.getMessage());
        }
    }

    private void joinGame(Context ctx) {
        try {
            handler = new Handler();
            handler.joinGame(ctx);
        } catch (IllegalArgumentException e) {
            handleError(ctx, 400, e.getMessage());
        } catch (UnauthorizedException e) {
            handleError(ctx, 401, e.getMessage());
        } catch (AlreadyTakenException e) {
            handleError(ctx, 403, e.getMessage());
        } catch (Exception e) {
            handleError(ctx, 500, e.getMessage());
        }
    }

    private void clearDB(Context ctx) {
        try {
            handler = new Handler();
            handler.clearAll();
        } catch (Exception e){
            handleError(ctx, 500, e.getMessage());
        }
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    private void handleError(Context ctx, int code, String message){
        ctx.status(code);
        ctx.result(new Gson().toJson(Map.of("message", "Error: %s".formatted(message))));
    }

    private void handleSuccess(Context ctx, Record response){
        ctx.contentType("application/json");
        var body = new Gson().toJson(response);
        ctx.result(body);
    }

    public void stop() {
        javalin.stop();
    }
}
